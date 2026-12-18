package com.example.demo.workspace;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "workspaces")
public class Workspace {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String name;
	private String slug;
	private String description;

	protected Workspace() {}

	public Workspace(String name, String slug, String description) {
		this.slug = slug;
		update(name, description);
	}

	void update(String name, String description) {
		if (name != null) this.name = name.strip();
		if (description != null) this.description = description.isBlank() ? null : description.strip();
	}

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getSlug() { return slug; }
	public String getDescription() { return description; }
}
