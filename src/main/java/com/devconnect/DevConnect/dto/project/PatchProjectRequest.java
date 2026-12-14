package com.devconnect.DevConnect.dto.project;

import java.util.List;

/**
 * Request DTO for partial update (PATCH) of an existing Project.
 * <p>
 * Null handling policy: Any field that is {@code null} (omitted or explicitly null in JSON)
 * leaves the existing value unchanged. Collection fields ({@code skills}, {@code techStack},
 * {@code memberIds}) are replaced when non-null (so {@code []} clears them) and untouched when {@code null}.
 */
public class PatchProjectRequest {

    private String projectTitle;
    private String projectDescription;
    private List<String> skills;
    private List<String> techStack;
    private Long ownerId;
    private String gitHubUrl;
    private List<Long> memberIds;

    public PatchProjectRequest() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public List<Long> getMemberIds() {
        return memberIds;
    }

    public void setMemberIds(List<Long> memberIds) {
        this.memberIds = memberIds;
    }
}
