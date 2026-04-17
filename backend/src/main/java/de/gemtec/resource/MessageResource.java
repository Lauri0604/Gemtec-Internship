package de.gemtec.resource;

import de.gemtec.entity.Group;
import de.gemtec.entity.Message;
import de.gemtec.entity.MessageDelete;
import de.gemtec.entity.Person;
import de.gemtec.service.TelegramService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Path("/api/message")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MessageResource {
    
    private static final Logger logger = Logger.getLogger(MessageResource.class);
    
    @Inject
    TelegramService telegramService;
    
    @GET
    public List<MessageDTO> getAll() {
        return Message.<Message>listAll().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }
    
    @POST
    @Path("/send")
    @Transactional
    public Response sendMessage(@Valid SendMessageRequest request) {
        try {
            // Validate group exists
            Group group = Group.findById(request.groupId);
            if (group == null) {
                return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse("Group not found"))
                    .build();
            }
            
            // Get active persons in group with Telegram Chat IDs
            List<Person> recipients = group.persons.stream()
                .filter(p -> p.aktiv && p.telegramChatId != null)
                .collect(Collectors.toList());
            
            if (recipients.isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse("No active recipients with Telegram Chat ID in this group"))
                    .build();
            }
            
            logger.infof("Sending Telegram message to group=%s recipients=%d title=%s", group.name, recipients.size(), request.title);
            
            // Create and save message record
            Message message = new Message();
            message.group = group;
            message.title = request.title;
            message.content = request.content;
            message.sentAt = LocalDateTime.now();
            message.status = "PENDING";
            message.persist();
            
            // Send via Telegram
            List<Long> chatIds = recipients.stream()
                .map(p -> p.telegramChatId)
                .collect(Collectors.toList());
            
            java.util.Map<Long, Boolean> sendResults = telegramService.sendMessageToGroup(group.name, request.title, request.content, recipients, message);
            
            boolean allSent = sendResults.values().stream().allMatch(Boolean::booleanValue);
            message.status = allSent ? "SENT" : "FAILED";
            message.errorMessage = sendResults.entrySet().stream()
                .filter(entry -> !entry.getValue())
                .map(entry -> "chatId=" + entry.getKey())
                .collect(Collectors.joining(", "));
            message.persist();
            
            logger.info("Message send finished for group: " + group.name + ", status=" + message.status);
            
            return Response.ok(new SendMessageResponse(
                "Message sent to " + recipients.size() + " recipients",
                recipients.stream().map(p -> p.name).collect(Collectors.toList())
            )).build();
            
        } catch (Exception e) {
            logger.error("Error sending message", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(new ErrorResponse("Error sending message: " + e.getMessage()))
                .build();
        }
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response deleteMessage(@PathParam("id") Long id) {
        Message message = Message.findById(id);
        if (message == null) {
            return Response.status(Response.Status.NOT_FOUND)
                .entity(new ErrorResponse("Message not found"))
                .build();
        }

        java.util.List<MessageDelete> deleteRecords = MessageDelete.list("message", message);
        if (deleteRecords == null || deleteRecords.isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorResponse("No Telegram delete records found for this message"))
                .build();
        }

        int deletedCount = 0;
        int skippedCount = 0;
        for (MessageDelete deleteRecord : deleteRecords) {
            if (deleteRecord.person == null || deleteRecord.person.telegramChatId == null || deleteRecord.received_message_id == null) {
                skippedCount++;
                continue;
            }
            boolean deleted = telegramService.deleteMessage(deleteRecord.person.telegramChatId, deleteRecord.received_message_id);
            if (deleted) {
                deletedCount++;
            }
        }

        String resultMessage = String.format("Delete requested for %d Telegram messages, %d succeeded, %d skipped", deleteRecords.size(), deletedCount, skippedCount);
        message.status = "DELETED";
        message.persist();

        logger.infof("Message delete endpoint called for message=%s group=%s: %s", id, message.group != null ? message.group.name : "<unknown>", resultMessage);

        return Response.ok(new SendMessageResponse(resultMessage, java.util.Collections.emptyList())).build();
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Response editMessage(@PathParam("id") Long id, @Valid EditMessageRequest request) {
        Message message = Message.findById(id);
        if (message == null) {
            return Response.status(Response.Status.NOT_FOUND)
                .entity(new ErrorResponse("Message not found"))
                .build();
        }

        java.util.List<MessageDelete> deleteRecords = MessageDelete.list("message", message);
        if (deleteRecords == null || deleteRecords.isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorResponse("No Telegram message records found for editing"))
                .build();
        }

        String formattedText = String.format("*%s*\n\n%s", escapeMarkdown(request.title), escapeMarkdown(request.content));

        int editedCount = 0;
        int failedCount = 0;
        for (MessageDelete deleteRecord : deleteRecords) {
            if (deleteRecord.person == null || deleteRecord.person.telegramChatId == null || deleteRecord.received_message_id == null) {
                failedCount++;
                continue;
            }
            boolean edited = telegramService.editMessage(deleteRecord.person.telegramChatId, deleteRecord.received_message_id, formattedText);
            if (edited) {
                editedCount++;
            } else {
                failedCount++;
            }
        }

        message.title = request.title;
        message.content = request.content;
        message.sentAt = LocalDateTime.now();
        message.status = editedCount > 0 ? "EDITED" : "EDIT_FAILED";
        message.persist();

        String resultMessage = String.format("Edit requested for %d Telegram messages, %d succeeded, %d failed", deleteRecords.size(), editedCount, failedCount);
        logger.infof("Message edit endpoint called for message=%s group=%s: %s", id, message.group != null ? message.group.name : "<unknown>", resultMessage);

        return Response.ok(new SendMessageResponse(resultMessage, java.util.Collections.emptyList())).build();
    }

    private String escapeMarkdown(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\")
                   .replace("*", "\\*")
                   .replace("_", "\\_")
                   .replace("`", "\\`")
                   .replace("[", "\\[")
                   .replace("]", "\\]")
                   .replace("(", "\\(")
                   .replace(")", "\\)")
                   .replace("~", "\\~")
                   .replace(">", "\\>")
                   .replace("#", "\\#")
                   .replace("+", "\\+")
                   .replace("-", "\\-")
                   .replace("=", "\\=")
                   .replace("|", "\\|")
                   .replace("{", "\\{")
                   .replace("}", "\\}")
                   .replace(".", "\\.")
                   .replace("!", "\\!");
    }

    private MessageDTO toDTO(Message message) {
        MessageDTO dto = new MessageDTO();
        dto.id = message.id;
        dto.groupId = message.group != null ? message.group.id : null;
        dto.groupName = message.group != null ? message.group.name : null;
        dto.title = message.title;
        dto.content = message.content;
        dto.sentAt = message.sentAt;
        dto.status = message.status;
        dto.errorMessage = message.errorMessage;
        dto.assigneeName = message.assigneeName;
        return dto;
    }
    
    // DTOs
    public static class SendMessageRequest {
        @NotNull(message = "Group ID is required")
        public Long groupId;
        
        @NotBlank(message = "Title is required")
        public String title;
        
        @NotBlank(message = "Content is required")
        public String content;
    }

    public static class EditMessageRequest {
        @NotBlank(message = "Title is required")
        public String title;
        
        @NotBlank(message = "Content is required")
        public String content;
    }
    
    public static class MessageDTO {
        public Long id;
        public Long groupId;
        public String groupName;
        public String title;
        public String content;
        public LocalDateTime sentAt;
        public String status;
        public String errorMessage;
        public String assigneeName;
    }
    
    public static class SendMessageResponse {
        public String message;
        public List<String> recipients;
        
        public SendMessageResponse(String message, List<String> recipients) {
            this.message = message;
            this.recipients = recipients;
        }
    }
    
    public static class ErrorResponse {
        public String error;
        
        public ErrorResponse(String error) {
            this.error = error;
        }
    }
}
