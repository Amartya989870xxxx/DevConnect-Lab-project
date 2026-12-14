package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    Optional<Project> findByProjectTitleIgnoreCase(String projectTitle);

    // Match skill in either p.skills (strings) or p.techStack (Skill entities); DISTINCT avoids duplicates
    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.skills s LEFT JOIN p.techStack t " +
            "WHERE LOWER(s) = LOWER(:skill) OR LOWER(t.name) = LOWER(:skill)")
    List<Project> findBySkill(@Param("skill") String skill);

    // Include projects where the developer is either the owner or a project member
    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.members m " +
            "WHERE p.projectOwner.id = :developerId OR m.developer.id = :developerId")
    List<Project> findByDeveloperId(@Param("developerId") Long developerId);
}
