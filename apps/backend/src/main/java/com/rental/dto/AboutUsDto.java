package com.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AboutUsDto {
	
	 private Long id;

    @NotBlank(message = "Title is mandatory")
    @Size(max = 100, message = "Title should not exceed 100 characters")
    private String title;

    @NotBlank(message = "Description is mandatory")
    @Size(min = 20, message = "Description should be at least 20 characters long")
    private String description;

    @NotBlank(message = "Image must be a valid image file (jpg, jpeg, png)")
    private String image;
    
    @NotBlank(message = "Mission is mandatory")
    private String mission;
    
    @NotBlank(message = "Vision is mandatory")
    private String vision;
    
    @NotBlank(message = "Our Story is mandatory")
    private String ourStory;
    
    @NotBlank(message = "Why Choose is mandatory")
    private String whyChoose;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getImage() {
		return image;
	}

	public void setImage(String image) {
		this.image = image;
	}

	public String getMission() {
		return mission;
	}

	public void setMission(String mission) {
		this.mission = mission;
	}

	public String getVision() {
		return vision;
	}

	public void setVision(String vision) {
		this.vision = vision;
	}

	public String getOurStory() {
		return ourStory;
	}

	public void setOurStory(String ourStory) {
		this.ourStory = ourStory;
	}

	public String getWhyChoose() {
		return whyChoose;
	}

	public void setWhyChoose(String whyChoose) {
		this.whyChoose = whyChoose;
	}
    
}

