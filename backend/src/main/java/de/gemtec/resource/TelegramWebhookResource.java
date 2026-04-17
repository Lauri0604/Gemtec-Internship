package de.gemtec.resource;

import de.gemtec.entity.Message;
import de.gemtec.entity.Person;
import de.gemtec.service.TelegramService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;

import java.util.List;

@Path("/api/telegram")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TelegramWebhookResource {

    private static final Logger logger = Logger.getLogger(TelegramWebhookResource.class);

    @Inject
    TelegramService telegramService;

    @POST
    @Path("/webhook")
    @Transactional
    public Response handleWebhook(String json) {
        try {
            logger.infof("=== WEBHOOK START ===");
            logger.infof("Received raw JSON from ngrok: %s", json);

            // Jackson ObjectMapper für DTO
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            TelegramUpdateDTO update = objectMapper.readValue(json, TelegramUpdateDTO.class);

            if (update.callback_query != null) {
                CallbackQueryDTO callback = update.callback_query;
                String data = callback.data;
                Long chatId = callback.from.id;
                String callbackQueryId = callback.id;

                logger.infof("Callback details: data=%s, chatId=%s, callbackQueryId=%s", data, chatId, callbackQueryId);

                if (data != null && data.startsWith("verify:")) {
                    String messageIdStr = data.substring(7);
                    Long messageId;
                    try {
                        messageId = Long.parseLong(messageIdStr);
                    } catch (NumberFormatException e) {
                        logger.errorf("Invalid messageId format: %s", messageIdStr);
                        telegramService.answerCallbackQuery(callbackQueryId, "Fehler: Ungültige Nachrichts-ID");
                        return Response.ok().build();
                    }

                    logger.infof("Processing verify callback for messageId=%s", messageId);

                    List<Person> allPersons = Person.listAll();
                    logger.infof("Total persons in DB: %d", allPersons.size());
                    for (Person p : allPersons) {
                        logger.infof("Person in DB: id=%s, name=%s, telegramChatId=%s", p.id, p.name, p.telegramChatId);
                    }

                    Person person = Person.find("telegramChatId = ?1", chatId).firstResult();

                    if (person == null) {
                        logger.warnf("Person not found for chatId=%s. Checking all persons again...", chatId);
                        List<Person> matchingPersons = Person.find("telegramChatId = ?1", chatId).list();
                        logger.warnf("Found %d persons with chatId=%s", matchingPersons.size(), chatId);
                        for (Person mp : matchingPersons) {
                            logger.warnf("Matching person: id=%s, name=%s, telegramChatId=%s", mp.id, mp.name, mp.telegramChatId);
                        }
                        telegramService.answerCallbackQuery(callbackQueryId, "Fehler: Person nicht gefunden. Chat ID: " + chatId);
                        return Response.ok().build();
                    }

                    logger.infof("Found person: id=%s, name=%s", person.id, person.name);

                    Message message = Message.findById(messageId);
                    if (message == null) {
                        logger.warnf("Message not found for id=%s", messageId);
                        telegramService.answerCallbackQuery(callbackQueryId, "Fehler: Nachricht nicht gefunden");
                        return Response.ok().build();
                    }

                    String oldAssignee = message.assigneeName;
                    message.assigneeName = person.name;
                    logger.infof("Setting assigneeName from '%s' to '%s'", oldAssignee, person.name);
                    message.persist();

                    logger.infof("Will delete Telegram message");
                    // Delete the Telegram message copy for all recipients.
                    telegramService.deleteMessageCopies(message);

                    logger.infof("Deleted all Telegram message copies for messageId=%s", messageId);
                    logger.infof("Deleted Telegram message");

                    // If needed, send a new message with cancel button to assignee:
                    // logger.infof("Sending new message with cancel button to assignee: %s (chatId=%s)", person.name, chatId);
                    // telegramService.sendCancelMessageToAssignee(message, chatId);

                    // Send a new plain message to assignee:
                    logger.infof("Sending new plain message to assignee: %s (chatId=%s)", person.name, chatId);
                    String formattedText = String.format("*%s*\n\n%s", 
                        telegramService.escapeMarkdown(message.title), 
                        telegramService.escapeMarkdown(message.content)
                    );
                    telegramService.sendMessage(chatId, formattedText);

                    telegramService.answerCallbackQuery(callbackQueryId, "✓ Bestätigung erfolgreich von " + person.name);
                    logger.infof("Message %s verified by %s", messageId, person.name);

                    logger.infof("=== WEBHOOK END SUCCESS ===");
                    return Response.ok().build();
                } else {
                    logger.warnf("Callback data does not start with 'verify:': %s", data);
                }
            } else {
                logger.debugf("Update has no callback query");
            }

            logger.infof("=== WEBHOOK END (no processing) ===");
            return Response.ok().build();

        } catch (Exception e) {
            logger.errorf(e, "Error handling Telegram webhook");
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).build();
        }
    }

    // --- DTO-Klassen ---
    public static class TelegramUpdateDTO {
        public Long update_id;
        public CallbackQueryDTO callback_query;
    }

    public static class CallbackQueryDTO {
        public String id;
        public UserDTO from;
        public MessageDTO message;
        public String data;
    }

    public static class UserDTO {
        public Long id;
        public boolean is_bot;
        public String first_name;
        public String language_code;
    }

    public static class MessageDTO {
        public Long message_id;
        public UserDTO from;
        public ChatDTO chat;
        public String text;
    }

    public static class ChatDTO {
        public Long id;
        public String first_name;
        public String type;
    }
}