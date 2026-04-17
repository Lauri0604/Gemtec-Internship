package de.gemtec.resource;

import de.gemtec.entity.Group;
import de.gemtec.entity.Person;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Path("/api/group")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class GroupResource {

    @GET
    public List<GroupDTO> getAll() {
        return Group.<Group>listAll().stream()
            .map(group -> toDTO(group))
            .collect(Collectors.toList());
    }

    @GET
    @Path("/{id}")
    public GroupDTO getById(@PathParam("id") Long id) {
        Group group = Group.findById(id);
        return group != null ? toDTO(group) : null;
    }

    @POST
    @Transactional
    public Response create(GroupRequest request) {
        // Validierung: Name darf nicht null oder leer sein
        if (request.name == null || request.name.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorResponse("Fehler: Gruppenname darf nicht leer sein."))
                .build();
        }
        
        // Validierung: Prüfen, ob Gruppe mit diesem Namen bereits existiert
        long existingGroups = Group.count("name = ?1", request.name.trim());
        if (existingGroups > 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorResponse("Fehler: Eine Gruppe mit dem Namen '" + request.name.trim() + "' existiert bereits."))
                .build();
        }
        
        // Personen laden, falls angegeben
        List<Person> persons = List.of();
        if (request.personIds != null && !request.personIds.isEmpty()) {
            persons = Person.list("id in ?1", request.personIds);
            
            // Validierung: Überprüfung, dass alle angeforderten Personen existieren
            if (persons.size() != request.personIds.size()) {
                return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("Fehler: Nicht alle angeforderten Personen existieren."))
                    .build();
            }
        }
        
        Group group = new Group();
        group.name = request.name.trim();
        group.persons = persons;
        group.persist();
        
        return Response.status(Response.Status.CREATED)
            .entity(toDTO(group))
            .build();
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Response update(@PathParam("id") Long id, GroupRequest request) {
        Group group = Group.findById(id);
        if (group == null) {
            return Response.status(Response.Status.NOT_FOUND)
                .entity(new ErrorResponse("Fehler: Gruppe mit ID " + id + " nicht gefunden."))
                .build();
        }
        
        // Validierung: Name darf nicht null oder leer sein
        if (request.name == null || request.name.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorResponse("Fehler: Gruppenname darf nicht leer sein."))
                .build();
        }
        
        // Validierung: Prüfen, ob bereits eine andere Gruppe mit diesem Namen existiert
        long existingGroups = Group.count("name = ?1 and id != ?2", request.name.trim(), id);
        if (existingGroups > 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorResponse("Fehler: Eine andere Gruppe mit dem Namen '" + request.name.trim() + "' existiert bereits."))
                .build();
        }
        
        group.name = request.name.trim();
        if (request.personIds != null) {
            group.persons = Person.list("id in ?1", request.personIds);
        }
        
        return Response.ok(toDTO(group)).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void delete(@PathParam("id") Long id) {
        Group.deleteById(id);
    }

    // Converter: Entity zu DTO
    private GroupDTO toDTO(Group group) {
        GroupDTO dto = new GroupDTO();
        dto.id = group.id;
        dto.name = group.name;
        dto.personIds = group.persons.stream()
                .map(p -> p.id)
                .collect(Collectors.toList());
        return dto;
    }

    // DTOs
    public static class GroupDTO {
        public Long id;
        public String name;
        public List<Long> personIds;
    }

    public static class GroupRequest {
        public String name;
        public List<Long> personIds;
    }

    public static class ErrorResponse {
        public String message;

        public ErrorResponse(String message) {
            this.message = message;
        }
    }
}
