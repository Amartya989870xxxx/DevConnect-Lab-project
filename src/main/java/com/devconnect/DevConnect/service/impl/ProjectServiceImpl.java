package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            ProjectMemberRepository projectMemberRepository,
            SkillResolver skillResolver
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true) // Keep session open while reading lazy owner, members & techStack
    public List<ProjectResponse> getAllProjects() {
        List<Project> projects = projectRepository.findAll();
        List<ProjectResponse> responses = new ArrayList<>();
        for (Project project : projects) {
            responses.add(toResponse(project));
        }
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponse> getProjectById(Long projectId) {
        return projectRepository.findById(projectId).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        List<Project> projects = projectRepository.findBySkill(skill.trim());
        List<ProjectResponse> responses = new ArrayList<>();
        for (Project project : projects) {
            responses.add(toResponse(project));
        }
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectByDeveloperId(Long developerId) {
        // Return 404 if the developer doesn't exist, rather than an empty list
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId);
        }
        List<Project> projects = projectRepository.findByDeveloperId(developerId);
        List<ProjectResponse> responses = new ArrayList<>();
        for (Project project : projects) {
            responses.add(toResponse(project));
        }
        return responses;
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        validateUniqueTitle(null, request.getProjectTitle());
        Developer owner = resolveDeveloper(request.getOwnerId(), "Owner developer");

        Project project = new Project();
        project.setProjectTitle(request.getProjectTitle());
        project.setProjectDescription(request.getProjectDescription());
        project.setSkills(copyStringList(request.getSkills()));
        project.setTechStack(skillResolver.resolveSkills(request.getTechStack()));
        project.setProjectOwner(owner);
        project.setGitHubUrl(request.getGitHubUrl());

        Project saved = projectRepository.save(project);
        syncMembers(saved, request.getMemberIds());
        return toResponse(projectRepository.save(saved));
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, UpdateProjectRequest request) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        validateUniqueTitle(projectId, request.getProjectTitle());
        Developer owner = resolveDeveloper(request.getOwnerId(), "Owner developer");

        // Full update (PUT): replace all mutable fields while keeping projectId and projectCreatedAt
        existing.setProjectTitle(request.getProjectTitle());
        existing.setProjectDescription(request.getProjectDescription());
        existing.setSkills(copyStringList(request.getSkills()));
        existing.setTechStack(skillResolver.resolveSkills(request.getTechStack()));
        existing.setProjectOwner(owner);
        existing.setGitHubUrl(request.getGitHubUrl());
        syncMembers(existing, request.getMemberIds());

        Project saved = projectRepository.save(existing);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, PatchProjectRequest request) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        validateUniqueTitle(projectId, request.getProjectTitle());

        // Partial update (PATCH): only overwrite fields that are non-null
        if (request.getProjectTitle() != null) {
            existing.setProjectTitle(request.getProjectTitle());
        }
        if (request.getProjectDescription() != null) {
            existing.setProjectDescription(request.getProjectDescription());
        }
        if (request.getSkills() != null) {
            existing.setSkills(copyStringList(request.getSkills()));
        }
        if (request.getTechStack() != null) {
            existing.setTechStack(skillResolver.resolveSkills(request.getTechStack()));
        }
        if (request.getOwnerId() != null) {
            existing.setProjectOwner(resolveDeveloper(request.getOwnerId(), "Owner developer"));
        }
        if (request.getGitHubUrl() != null) {
            existing.setGitHubUrl(request.getGitHubUrl());
        }
        if (request.getMemberIds() != null) {
            syncMembers(existing, request.getMemberIds());
        }

        Project saved = projectRepository.save(existing);
        return toResponse(saved);
    }

    private void validateUniqueTitle(Long currentProjectId, String projectTitle) {
        if (projectTitle == null) {
            return;
        }
        Optional<Project> byTitle = projectRepository.findByProjectTitleIgnoreCase(projectTitle);
        if (byTitle.isPresent() && (currentProjectId == null || !byTitle.get().getProjectId().equals(currentProjectId))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Project with title '" + projectTitle + "' already exists");
        }
    }

    private Developer resolveDeveloper(Long developerId, String label) {
        if (developerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " ID is required");
        }
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, label + " not found with id: " + developerId));
    }

    // Sync both project.memberIds and project.members (ProjectMember rows) cleanly
    private void syncMembers(Project project, List<Long> requestedMemberIds) {
        Set<Long> uniqueIds = new LinkedHashSet<>();
        if (requestedMemberIds != null) {
            for (Long id : requestedMemberIds) {
                if (id != null) {
                    uniqueIds.add(id);
                }
            }
        }

        project.setMemberIds(new ArrayList<>(uniqueIds));

        Map<Long, ProjectMember> existingByDevId = new HashMap<>();
        for (ProjectMember pm : project.getMembers()) {
            existingByDevId.put(pm.getDeveloper().getId(), pm);
        }

        // Delete members that were removed from the list
        List<ProjectMember> toRemove = new ArrayList<>();
        for (ProjectMember pm : project.getMembers()) {
            if (!uniqueIds.contains(pm.getDeveloper().getId())) {
                toRemove.add(pm);
            }
        }
        if (!toRemove.isEmpty()) {
            project.getMembers().removeAll(toRemove);
            projectMemberRepository.deleteAll(toRemove);
        }

        // Add any newly requested members
        for (Long memberId : uniqueIds) {
            if (!existingByDevId.containsKey(memberId)) {
                Developer memberDev = resolveDeveloper(memberId, "Member developer");
                ProjectMember pm = new ProjectMember();
                pm.setProject(project);
                pm.setDeveloper(memberDev);
                boolean isOwner = project.getProjectOwner() != null
                        && project.getProjectOwner().getId().equals(memberId);
                pm.setRole(isOwner ? ProjectMemberRole.ADMIN : ProjectMemberRole.MEMBER);
                project.getMembers().add(pm);
            }
        }
    }

    private List<String> copyStringList(List<String> input) {
        if (input == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(input);
    }

    // Map Project entity to bounded ProjectResponse DTO
    private ProjectResponse toResponse(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setProjectTitle(project.getProjectTitle());
        response.setProjectDescription(project.getProjectDescription());
        response.setSkills(copyStringList(project.getSkills()));
        response.setGitHubUrl(project.getGitHubUrl());
        response.setProjectCreatedAt(project.getProjectCreatedAt());
        response.setMemberIds(project.getMemberIds() == null ? List.of() : new ArrayList<>(project.getMemberIds()));

        List<String> techStackNames = new ArrayList<>();
        if (project.getTechStack() != null) {
            for (Skill skill : project.getTechStack()) {
                techStackNames.add(skill.getName());
            }
        }
        response.setTechStack(techStackNames);

        Developer owner = project.getProjectOwner();
        if (owner != null) {
            response.setOwner(new ProjectResponse.DeveloperSummary(
                    owner.getId(), owner.getName(), owner.getEmail()));
        }

        List<ProjectResponse.ProjectMemberSummary> memberSummaries = new ArrayList<>();
        if (project.getMembers() != null) {
            for (ProjectMember pm : project.getMembers()) {
                memberSummaries.add(new ProjectResponse.ProjectMemberSummary(
                        pm.getDeveloper().getId(),
                        pm.getDeveloper().getName(),
                        pm.getRole(),
                        pm.getJoinedAt()));
            }
        }
        response.setMembers(memberSummaries);

        return response;
    }
}
