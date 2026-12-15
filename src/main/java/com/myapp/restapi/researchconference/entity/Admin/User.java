package com.myapp.restapi.researchconference.entity.Admin;

import com.fasterxml.jackson.annotation.JsonFilter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table (name = "user",schema = "public")
public class User  {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_seq")
    @SequenceGenerator(name = "user_seq", sequenceName = "user_id_seq", allocationSize = 1)
    @Column(name = "id")
    private int id;
    @Column(name = "username")
    private String userName;
    @Column(name = "password")
    // Read from request bodies, never written to responses
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @ManyToOne (cascade =
            {CascadeType.DETACH,CascadeType.PERSIST, CascadeType.REFRESH, CascadeType.REFRESH})
    @JoinColumn(name = "roles", referencedColumnName = "roles")
    private Role role;
    @Column(name = "active")
    private int active;

    @OneToOne(cascade = {
            CascadeType.ALL
    })
    @JoinColumn (name = "user_id", referencedColumnName = "id")
    @JsonManagedReference
    @Valid
    private Userdetails userdetails;


}
