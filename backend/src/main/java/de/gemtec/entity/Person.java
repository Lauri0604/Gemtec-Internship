package de.gemtec.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToMany;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.List;

@Entity
public class Person extends PanacheEntity {
    @NotBlank(message = "Name darf nicht leer sein")
    @Pattern(regexp = "^[a-zA-ZäöüßÄÖÜ\\s]+$", message = "Name darf nur aus Buchstaben bestehen")
    public String name;
    public boolean aktiv;
    
    // Telegram Chat ID für Bot-Nachrichtenversand
    public Long telegramChatId;
    
    @ManyToMany(mappedBy = "persons", fetch = FetchType.EAGER)
    public List<Group> groups;
}