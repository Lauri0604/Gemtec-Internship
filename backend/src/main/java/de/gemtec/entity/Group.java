package de.gemtec.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.List;

@Entity
@Table(name = "groups")
public class Group extends PanacheEntity {
    public String name;
    
    @ManyToMany
    @JoinTable(
        name = "group_person",
        joinColumns = @JoinColumn(name = "groups_id"),
        inverseJoinColumns = @JoinColumn(name = "persons_id")
    )
    public List<Person> persons;
}
