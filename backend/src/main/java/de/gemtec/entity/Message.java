package de.gemtec.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "messages")
public class Message extends PanacheEntity {
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    public Group group;
    
    public String title;
    
    @Column(columnDefinition = "TEXT")
    public String content;
    
    public LocalDateTime sentAt;
    
    public String status; // "PENDING", "SENT", "FAILED"
    
    public String errorMessage;
    
    public String assigneeName; // Name der Person, die die Nachricht bestätigt hat
}
