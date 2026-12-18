package com.example.demo.workspace;

import org.springframework.data.jpa.repository.JpaRepository;

interface WorkspaceRepository extends JpaRepository<Workspace, Long> {

	boolean existsBySlug(String slug);
}
