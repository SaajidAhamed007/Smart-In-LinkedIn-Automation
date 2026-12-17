package com.hasa.linkedIn.Post.Generator.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role = "USER";

    private LocalDateTime createdAt;

    @JsonIgnore
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Post> posts;

    @Column(length = 500)
    private String linkedinAccessToken;

    @Column(length = 500)
    private String linkedinRefreshToken;

    private LocalDateTime linkedinTokenExpiry;

    @Column(length = 100)
    private String linkedinUserId;

    @Column(length = 1000)
    private String profilePicture;

    private Boolean linkedinConnected = false;

    public User() {
    }

    public User(Long id, String name, String email, String password,
                LocalDateTime createdAt, List<Post> posts) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.createdAt = createdAt;
        this.posts = posts;
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<Post> getPosts() {
        return posts;
    }

    public void setPosts(List<Post> posts) {
        this.posts = posts;
    }

    public String getLinkedinAccessToken() {
        return linkedinAccessToken;
    }

    public void setLinkedinAccessToken(String linkedinAccessToken) {
        this.linkedinAccessToken = linkedinAccessToken;
    }

    public String getLinkedinRefreshToken() {
        return linkedinRefreshToken;
    }

    public void setLinkedinRefreshToken(String linkedinRefreshToken) {
        this.linkedinRefreshToken = linkedinRefreshToken;
    }

    public LocalDateTime getLinkedinTokenExpiry() {
        return linkedinTokenExpiry;
    }

    public void setLinkedinTokenExpiry(LocalDateTime linkedinTokenExpiry) {
        this.linkedinTokenExpiry = linkedinTokenExpiry;
    }

    public String getLinkedinUserId() {
        return linkedinUserId;
    }

    public void setLinkedinUserId(String linkedinUserId) {
        this.linkedinUserId = linkedinUserId;
    }

    public Boolean getLinkedinConnected() {
        return linkedinConnected;
    }

    public void setLinkedinConnected(Boolean linkedinConnected) {
        this.linkedinConnected = linkedinConnected;
    }

    public String getProfilePicture() {
        return profilePicture;
    }

    public void setProfilePicture(String profilePicture) {
        this.profilePicture = profilePicture;
    }
}
