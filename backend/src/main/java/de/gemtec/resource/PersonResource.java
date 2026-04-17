package de.gemtec.resource;

import de.gemtec.entity.Group;
import de.gemtec.entity.Person;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Path("/api/person")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PersonResource {

    @GET
    public List<PersonDTO> getAll() {
        return Person.<Person>listAll().stream()
            .map(person -> toDTO(person))
            .collect(Collectors.toList());
    }

    @GET
    @Path("/{id}")
    public PersonDTO getById(@PathParam("id") Long id) {
        Person person = Person.findById(id);
        return person != null ? toDTO(person) : null;
    }

    @POST
    @Transactional
    public PersonDTO create(@Valid PersonRequest request) {
        // 1) Person ohne Gruppenzuordnung anlegen (inverse Side)
        Person person = new Person();
        person.name = request.name;
        person.aktiv = request.aktiv;
        person.telegramChatId = request.telegramChatId;
        person.persist();

        // 2) Falls Gruppen angegeben sind: Owning Side anpassen (Group.persons)
        if (request.groupIds != null && !request.groupIds.isEmpty()) {
            List<Group> groups = Group.list("id in ?1", request.groupIds);
            if (groups.size() != request.groupIds.size()) {
                throw new WebApplicationException("Mindestens eine angegebene Gruppe existiert nicht.", Response.Status.BAD_REQUEST);
            }

            for (Group group : groups) {
                if (group.persons == null) {
                    group.persons = new ArrayList<>();
                }
                if (!group.persons.contains(person)) {
                    group.persons.add(person);
                }
            }

            // Offensichtlich ist Person.groups inverse Side, aber setzen für DTO-Output nutzen
            person.groups = groups;
        } else {
            person.groups = new ArrayList<>();
        }

        return toDTO(person);
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public PersonDTO update(@PathParam("id") Long id, @Valid PersonRequest request) {
        Person person = Person.findById(id);
        if (person == null) {
            throw new WebApplicationException("Person nicht gefunden", 404);
        }

        // Basisdaten
        person.name = request.name;
        person.aktiv = request.aktiv;
        person.telegramChatId = request.telegramChatId;

        // 1. Alle alten Beziehungen entfernen (owning side!)
        List<Group> allGroups = Group.listAll();
        for (Group group : allGroups) {
            if (group.persons != null && group.persons.contains(person)) {
                group.persons.remove(person);
            }
        }

        // 2. Neue Gruppen setzen
        if (request.groupIds != null && !request.groupIds.isEmpty()) {
            List<Group> newGroups = Group.list("id in ?1", request.groupIds);

            if (newGroups.size() != request.groupIds.size()) {
                throw new WebApplicationException("Ungültige Gruppen-IDs", 400);
            }

            for (Group group : newGroups) {
                if (group.persons == null) {
                    group.persons = new ArrayList<>();
                }
                group.persons.add(person); // ✅ owning side
            }

            person.groups = newGroups; // nur für DTO
        } else {
            person.groups = new ArrayList<>();
        }

        return toDTO(person);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response delete(@PathParam("id") Long id) {
        Person person = Person.findById(id);
        if (person == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        // Alle Gruppen der Person laden und die Person von diesen entfernen
        List<Group> groups = Group.listAll();
        for (Group group : groups) {
            if (group.persons != null && group.persons.contains(person)) {
                group.persons.remove(person);
            }
        }

        // Person löschen
        person.delete();
        return Response.noContent().build();
    }

    // Converter: Entity zu DTO
    private PersonDTO toDTO(Person person) {
        PersonDTO dto = new PersonDTO();
        dto.id = person.id;
        dto.name = person.name;
        dto.aktiv = person.aktiv;
        dto.telegramChatId = person.telegramChatId;
        dto.groupIds = person.groups != null ? person.groups.stream()
                .map(g -> g.id)
                .collect(Collectors.toList()) : List.of();
        return dto;
    }

    // DTOs
    public static class PersonDTO {
        public Long id;
        public String name;
        public boolean aktiv;
        public Long telegramChatId;
        public List<Long> groupIds;
    }

    public static class PersonRequest {
        @jakarta.validation.constraints.NotBlank(message = "Name darf nicht leer sein")
        @jakarta.validation.constraints.Pattern(regexp = "^[a-zA-ZäöüßÄÖÜ\\s]+$", message = "Name darf nur aus Buchstaben bestehen")
        public String name;
        public boolean aktiv;
        public Long telegramChatId;
        public List<Long> groupIds;
    }
}