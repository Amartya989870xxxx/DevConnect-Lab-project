package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true) // Keep session open while reading lazy skills & ownedProjects
    public List<DeveloperResponse> getAllDevelopers() {
        List<Developer> developers = developerRepository.findAll();
        List<DeveloperResponse> responses = new ArrayList<>();
        for (Developer dev : developers) {
            responses.add(toResponse(dev));
        }
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponse> getDeveloperById(Long id) {
        return developerRepository.findById(id).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDeveloperBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        List<Developer> developers = developerRepository.getDeveloperBySkill(skill.trim());
        List<DeveloperResponse> responses = new ArrayList<>();
        for (Developer dev : developers) {
            responses.add(toResponse(dev));
        }
        return responses;
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        validateUniqueConstraints(null, request.getEmail(), request.getPhoneNumber());

        Developer developer = new Developer();
        developer.setName(request.getName());
        developer.setPhoneNumber(request.getPhoneNumber());
        developer.setEmail(request.getEmail());
        developer.setBio(request.getBio());
        developer.setCity(request.getCity());
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubInURL(request.getGithubUrl());
        developer.setLinkedInURL(request.getLinkedInUrl());
        developer.setSkills(skillResolver.resolveSkills(request.getSkills()));

        Developer saved = developerRepository.save(developer);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, UpdateDeveloperRequest request) {
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));

        // Check email/phone against other developers so we don't collide on unique columns
        validateUniqueConstraints(id, request.getEmail(), request.getPhoneNumber());

        // Full update (PUT): replace all mutable fields while keeping id and createdAt intact
        existing.setName(request.getName());
        existing.setPhoneNumber(request.getPhoneNumber());
        existing.setEmail(request.getEmail());
        existing.setBio(request.getBio());
        existing.setCity(request.getCity());
        existing.setYearsOfExperience(request.getYearsOfExperience());
        existing.setGithubInURL(request.getGithubUrl());
        existing.setLinkedInURL(request.getLinkedInUrl());
        existing.setSkills(skillResolver.resolveSkills(request.getSkills()));

        Developer saved = developerRepository.save(existing);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest request) {
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));

        validateUniqueConstraints(id, request.getEmail(), request.getPhoneNumber());

        // Partial update (PATCH): only overwrite fields that are non-null
        if (request.getName() != null) {
            existing.setName(request.getName());
        }
        if (request.getPhoneNumber() != null) {
            existing.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getEmail() != null) {
            existing.setEmail(request.getEmail());
        }
        if (request.getBio() != null) {
            existing.setBio(request.getBio());
        }
        if (request.getCity() != null) {
            existing.setCity(request.getCity());
        }
        if (request.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGithubUrl() != null) {
            existing.setGithubInURL(request.getGithubUrl());
        }
        if (request.getLinkedInUrl() != null) {
            existing.setLinkedInURL(request.getLinkedInUrl());
        }
        if (request.getSkills() != null) {
            existing.setSkills(skillResolver.resolveSkills(request.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return toResponse(saved);
    }

    private void validateUniqueConstraints(Long currentId, String email, String phoneNumber) {
        if (email != null) {
            Optional<Developer> byEmail = developerRepository.findByEmail(email);
            if (byEmail.isPresent() && (currentId == null || !byEmail.get().getId().equals(currentId))) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Developer with email '" + email + "' already exists");
            }
        }
        if (phoneNumber != null) {
            Optional<Developer> byPhone = developerRepository.findByPhoneNumber(phoneNumber);
            if (byPhone.isPresent() && (currentId == null || !byPhone.get().getId().equals(currentId))) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Developer with phoneNumber '" + phoneNumber + "' already exists");
            }
        }
    }

    // Map Developer entity to DeveloperResponse DTO (avoids exposing entity/recursive graphs)
    private DeveloperResponse toResponse(Developer developer) {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(developer.getId());
        response.setName(developer.getName());
        response.setPhoneNumber(developer.getPhoneNumber());
        response.setEmail(developer.getEmail());
        response.setBio(developer.getBio());
        response.setCity(developer.getCity());
        response.setLinkedInUrl(developer.getLinkedInURL());
        response.setGithubUrl(developer.getGithubInURL());
        response.setYearsOfExperience(developer.getYearsOfExperience());
        response.setCreatedAt(developer.getCreatedAt());
        response.setUpdatedAt(developer.getUpdatedAt());

        List<String> skillNames = new ArrayList<>();
        if (developer.getSkills() != null) {
            for (Skill skill : developer.getSkills()) {
                skillNames.add(skill.getName());
            }
        }
        response.setSkills(skillNames);

        List<DeveloperResponse.ProjectSummary> ownedSummaries = new ArrayList<>();
        if (developer.getOwnedProjects() != null) {
            for (Project project : developer.getOwnedProjects()) {
                ownedSummaries.add(new DeveloperResponse.ProjectSummary(
                        project.getProjectId(), project.getProjectTitle()));
            }
        }
        response.setOwnedProjects(ownedSummaries);

        return response;
    }
}
