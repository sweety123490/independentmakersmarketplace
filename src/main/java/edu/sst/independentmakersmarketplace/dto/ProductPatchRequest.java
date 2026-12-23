package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ProductPatchRequest {

    @Size(max = 150, message = "Product name must be at most 150 characters")
    private String name;
    private boolean nameProvided;

    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;
    private boolean descriptionProvided;

    private List<String> tags;
    private boolean tagsProvided;

    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;
    private boolean ownerIdProvided;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    public boolean hasName() {
        return nameProvided;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    public boolean hasDescription() {
        return descriptionProvided;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsProvided = true;
    }

    public boolean hasTags() {
        return tagsProvided;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    public boolean hasOwnerId() {
        return ownerIdProvided;
    }
}
