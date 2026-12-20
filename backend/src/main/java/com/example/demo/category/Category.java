package com.example.demo.category;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categories")
public class Category {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private long workspaceId;
	private String name;
	private String color;
	private String description;
	private boolean active = true;

	protected Category() {}

	public Category(long workspaceId, String name, String color, String description) {
		this.workspaceId = workspaceId;
		update(name, color, description, true);
	}

	void update(String name, String color, String description, Boolean active) {
		if (name != null) this.name = name.strip();
		if (color != null) this.color = color;
		if (description != null) this.description = description.isBlank() ? null : description.strip();
		if (active != null) this.active = active;
	}

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getColor() { return color; }

	CategoryView view() {
		return new CategoryView(id, name, color, description, active);
	}

	boolean isActive() { return active; }
}
