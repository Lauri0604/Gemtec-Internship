package de.gemtec.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "message_delete")
public class MessageDelete extends PanacheEntity {

    @ManyToOne
    @JoinColumn(name = "person_id", nullable = false)
    public Person person;

    @ManyToOne
    @JoinColumn(name = "message_id", nullable = false)
    public Message message;

    // Received message ID from Telegram webhook
    public Long received_message_id;

}