package com.ExamSeure102.org;

import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.*;

/**
 * Represents a College without Lombok.
 */
@Entity
@Table(name = "college")
public class College extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false, unique = true)
    private String customId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "admin_user_id")
    private AppUser admin; // owner admin

    // =======================
    // Constructors
    // =======================
    public College() {
    }

    public College(String name, String customId, AppUser admin) {
        this.name = name;
        this.customId = customId;
        this.admin = admin;
    }

    // =======================
    // Getters & Setters
    // =======================
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCustomId() {
        return customId;
    }

    public void setCustomId(String customId) {
        this.customId = customId;
    }

    public AppUser getAdmin() {
        return admin;
    }

    public void setAdmin(AppUser admin) {
        this.admin = admin;
    }

    // =======================
    // Builder (manual)
    // =======================
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String name;
        private String customId;
        private AppUser admin;

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder customId(String customId) {
            this.customId = customId;
            return this;
        }

        public Builder admin(AppUser admin) {
            this.admin = admin;
            return this;
        }

        public College build() {
            return new College(name, customId, admin);
        }
    }
}
