package com.rental.entity;

import jakarta.persistence.*;

/**
 * 
 */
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
    private String mission;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String vision;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String ourStory;
    
    @Column(columnDefinition = "TEXT", nullable = false)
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
