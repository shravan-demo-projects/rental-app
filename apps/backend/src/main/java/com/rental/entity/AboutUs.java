package com.rental.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "about_us")
public class AboutUs {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    private String image;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String ourMission;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String ourVision;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String ourStory;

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

	public String getOurMission() {
		return ourMission;
	}

	public void setOurMission(String ourMission) {
		this.ourMission = ourMission;
	}

	public String getOurVision() {
		return ourVision;
	}

	public void setOurVision(String ourVision) {
		this.ourVision = ourVision;
	}

	public String getOurStory() {
		return ourStory;
	}

	public void setOurStory(String ourStory) {
		this.ourStory = ourStory;
	}

    
}
