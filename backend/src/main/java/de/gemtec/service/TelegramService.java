package de.gemtec.service;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetWebhook;
import com.pengrad.telegrambot.request.AnswerCallbackQuery;
import com.pengrad.telegrambot.request.DeleteMessage;
import com.pengrad.telegrambot.request.EditMessageText;
import com.pengrad.telegrambot.response.SendResponse;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.model.Update;
import de.gemtec.entity.Message;
import de.gemtec.entity.MessageDelete;
import de.gemtec.entity.Person;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

@ApplicationScoped
public class TelegramService {
    
    private static final Logger logger = Logger.getLogger(TelegramService.class);
    
    private TelegramBot bot;
    
    @Inject
    public TelegramService(
            @ConfigProperty(name = "telegram.bot.token") String botToken,
            @ConfigProperty(name = "telegram.bot.webhook-url", defaultValue = "") String webhookUrl) {
        if (botToken != null && !botToken.isEmpty()) {
            this.bot = new TelegramBot(botToken);
            logger.info("Telegram Bot initialized successfully");
            if (webhookUrl != null && !webhookUrl.isBlank()) {
                registerWebhook(webhookUrl);
            } else {
                logger.warn("Telegram webhook URL not configured; webhook registration skipped");
            }
        } else {
            logger.warn("Telegram Bot token not configured");
        }
    }
    
    public boolean sendMessage(Long chatId, String text) {
        if (bot == null || chatId == null) {
            logger.warnf("Cannot send Telegram message: botInitialized=%s, chatId=%s", bot != null, chatId);
            return false;
        }
        
        try {
            String baseUrl = "https://api.telegram.org/bot%s/sendMessage";
        // Log nur die ersten 8 Zeichen des Tokens + Maskierung
        String tokenPreview = (bot.getToken() != null && bot.getToken().length() > 8) 
            ? bot.getToken().substring(0, 8) + "..." 
            : "<null>";
        String url = String.format(baseUrl, tokenPreview);

        logger.infof("Sending POST request to Telegram API: url=%s, chatId=%s, textLength=%d", 
            url, chatId, text == null ? 0 : text.length());

            logger.debug("Preparing Telegram message for chatId=" + chatId +", textLength=" + (text == null ? 0 : text.length()));
            SendMessage request = new SendMessage(chatId, text).parseMode(com.pengrad.telegrambot.model.request.ParseMode.MarkdownV2);
            SendResponse response = bot.execute(request);

            // Gebe SendReponse aus:
            logger.infof("SendResponse: %s", response.toString());

            if (response.isOk()) {
                logger.infof("Telegram message sent successfully to chatId=%s", chatId);
                return true;
            } else {
                logger.errorf("Failed to send Telegram message to chatId=%s: %s", chatId, response.description());
                return false;
            }
        } catch (Exception e) {
            logger.errorf(e, "Error sending Telegram message to chatId=%s", chatId);
            return false;
        }
    }
    
    // Used for sending messages with buttons (verify and cancel)
    public SendResponse sendMessageWithButton(Long chatId, String text, String buttonText, String callbackData) {
        if (bot == null || chatId == null) {
            logger.warnf("Cannot send Telegram message: botInitialized=%s, chatId=%s", bot != null, chatId);
            return null;
        }
        
        try {
            InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup(
                new InlineKeyboardButton(buttonText).callbackData(callbackData)
            );
            
            SendMessage request = new SendMessage(chatId, text)
                .parseMode(com.pengrad.telegrambot.model.request.ParseMode.MarkdownV2)
                .replyMarkup(keyboard);
            
            SendResponse response = bot.execute(request);
            
            if (response.isOk()) {
                logger.infof("Telegram message with button sent successfully to chatId=%s", chatId);
            } else {
                logger.errorf("Failed to send Telegram message to chatId=%s: %s", chatId, response.description());
            }
            return response;
        } catch (Exception e) {
            logger.errorf(e, "Error sending Telegram message to chatId=%s", chatId);
            return null;
        }
    }

    public SendResponse sendMessageWithVerifyButton(Long chatId, String text, Long messageId) {
        return sendMessageWithButton(chatId, text, "Bestätigen", "verify:" + messageId);
    }

    public SendResponse sendMessageWithCancelButton(Long chatId, String text, Long messageId) {
        return sendMessageWithButton(chatId, text, "Abbrechen", "cancel:" + messageId);
    }

    // Not used yet
    public SendResponse sendCancelMessageToAssignee(Message message, Long chatId) {
        if (message == null || chatId == null) return null;
        String formattedText = String.format(
            "*%s*\n\n%s",
            escapeMarkdown(message.title), escapeMarkdown(message.content)
        );
        return sendMessageWithCancelButton(chatId, formattedText, message.id);
    }
    
    public void answerCallbackQuery(String callbackQueryId, String text) {
        if (bot == null) {
            logger.warn("Cannot answer callback query: bot not initialized");
            return;
        }
        
        try {
            AnswerCallbackQuery request = new AnswerCallbackQuery(callbackQueryId).text(text);
            var response = bot.execute(request);
            if (response.isOk()) {
                logger.debugf("Callback query answered successfully: %s", callbackQueryId);
            } else {
                logger.warnf("Failed to answer callback query %s: %s", callbackQueryId, response.description());
            }
        } catch (Exception e) {
            logger.errorf(e, "Error answering callback query %s", callbackQueryId);
        }
    }
    
    public java.util.Map<Long, Boolean> sendMessageToGroup(String groupName, String title, String content, java.util.List<Person> recipients, Message message) {
        String formattedText = String.format(
            "*%s*\n\n%s",
            escapeMarkdown(title), escapeMarkdown(content)
        );
        
        java.util.Map<Long, Boolean> results = new java.util.HashMap<>();
        if (recipients == null || recipients.isEmpty()) {
            logger.warnf("No Telegram recipients configured for group=%s title=%s", safeValue(groupName), safeValue(title));
            return results;
        }
        
        logger.infof("Sending Telegram group message to group=%s title=%s recipients=%d", safeValue(groupName), safeValue(title), recipients.size());
        for (Person recipient : recipients) {
            Long chatId = recipient.telegramChatId;
            if (chatId == null) {
                logger.warnf("Skipping recipient without chatId for person id=%s", recipient.id);
                continue;
            }
            SendResponse response = sendMessageWithVerifyButton(chatId, formattedText, message.id);
            boolean success = response != null && response.isOk();
            results.put(chatId, success);

            if (success && response.message() != null) {
                MessageDelete messageDelete = new MessageDelete();
                messageDelete.message = message;
                messageDelete.person = recipient;
                messageDelete.received_message_id = Long.valueOf(response.message().messageId());
                messageDelete.persist();
                logger.infof("Saved received_message_id=%s for message=%s person=%s", messageDelete.received_message_id, message.id, recipient.id);
            } else if (response == null) {
                logger.errorf("Telegram send returned null response for chatId=%s", chatId);
            }
        }
        
        long successCount = results.values().stream().filter(Boolean::booleanValue).count();
        long failureCount = results.size() - successCount;
        if (failureCount == 0) {
            logger.infof("Telegram group send completed for group=%s: %d/%d messages delivered", safeValue(groupName), successCount, results.size());
        } else {
            String failedIds = results.entrySet().stream()
                .filter(entry -> !entry.getValue())
                .map(entry -> String.valueOf(entry.getKey()))
                .collect(java.util.stream.Collectors.joining(","));
            logger.warnf("Telegram group send completed for group=%s: %d/%d messages delivered, failed chatIds=[%s]", safeValue(groupName), successCount, results.size(), failedIds);
        }
        return results;
    }
    
    public void deleteMessageCopies(Message message) {
        logger.infof("Deleting all Telegram message copies for messageId=%s", message.id);
        if (message == null) {
            logger.warn("Cannot delete message copies: message is null");
            return;
        }

        java.util.List<MessageDelete> deleteRecords = MessageDelete.list("message", message);
        if (deleteRecords == null || deleteRecords.isEmpty()) {
            logger.debugf("No message delete records found for message=%s", message.id);
            return;
        }

        for (MessageDelete deleteRecord : deleteRecords) {
            if (deleteRecord == null || deleteRecord.person == null || deleteRecord.received_message_id == null) {
                continue;
            }
            if (deleteRecord.person.telegramChatId == null) {
                logger.warnf("Skipping delete for person=%s because chatId is null", deleteRecord.person.id);
                continue;
            }

            boolean deleted = deleteMessage(deleteRecord.person.telegramChatId, deleteRecord.received_message_id);
            if (deleted) {
                deleteRecord.delete();
                logger.infof("Deleted Telegram message copy for person=%s message=%s", deleteRecord.person.id, message.id);
            } else {
                logger.warnf("Could not delete Telegram message copy for person=%s message=%s", deleteRecord.person.id, message.id);
            }
        }
    }
    
    public boolean deleteMessage(Long chatId, Long messageId) {
        if (bot == null || chatId == null || messageId == null) {
            logger.warnf("Cannot delete Telegram message: botInitialized=%s, chatId=%s, messageId=%s", bot != null, chatId, messageId);
            return false;
        }

        try {
            var response = bot.execute(new DeleteMessage(chatId, messageId.intValue()));
            if (response.isOk()) {
                logger.infof("Telegram message deleted successfully: chatId=%s messageId=%s", chatId, messageId);
                return true;
            }
            logger.warnf("Failed to delete Telegram message: chatId=%s messageId=%s description=%s", chatId, messageId, response.description());
            return false;
        } catch (Exception e) {
            logger.errorf(e, "Error deleting Telegram message: chatId=%s messageId=%s", chatId, messageId);
            return false;
        }
    }

    public boolean editMessage(Long chatId, Long messageId, String newText) {
        if (bot == null || chatId == null || messageId == null || newText == null) {
            logger.warnf("Cannot edit Telegram message: botInitialized=%s, chatId=%s, messageId=%s, textProvided=%s", bot != null, chatId, messageId, newText != null);
            return false;
        }

        try {
            var response = bot.execute(new EditMessageText(chatId, messageId.intValue(), newText)
                .parseMode(com.pengrad.telegrambot.model.request.ParseMode.MarkdownV2));
            if (response.isOk()) {
                logger.infof("Telegram message edited successfully: chatId=%s messageId=%s", chatId, messageId);
                return true;
            }
            logger.warnf("Failed to edit Telegram message: chatId=%s messageId=%s description=%s", chatId, messageId, response.description());
            return false;
        } catch (Exception e) {
            logger.errorf(e, "Error editing Telegram message: chatId=%s messageId=%s", chatId, messageId);
            return false;
        }
    }

    public String escapeMarkdown(String text) {
    if (text == null) return "";
    return text.replace("_", "\\_")
               .replace("*", "\\*")
               .replace("[", "\\[")
               .replace("]", "\\]")
               .replace("(", "\\(")
               .replace(")", "\\)")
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
    
    private String safeValue(String value) {
        return value == null ? "<null>" : value.replaceAll("\\s+", " ").trim();
    }

    private void registerWebhook(String webhookUrl) {
        if (bot == null) {
            logger.warn("Cannot register webhook: bot not initialized");
            return;
        }

        try {
            SetWebhook request = new SetWebhook().url(webhookUrl);
            var response = bot.execute(request);
            if (response.isOk()) {
                logger.infof("Telegram webhook registered successfully: %s", webhookUrl);
            } else {
                logger.errorf("Failed to register Telegram webhook: %s", response.description());
            }
        } catch (Exception e) {
            logger.errorf(e, "Error registering Telegram webhook at %s", webhookUrl);
        }
    }
}
