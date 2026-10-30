package com.gummi.talent.service;

import com.gummi.talent.dto.AddSkillRequest;
import com.gummi.talent.model.BuilderSkill;
import com.gummi.talent.repository.BuilderSkillRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class BuilderSkillService {

    private final BuilderSkillRepository builderSkillRepository;

    public BuilderSkillService(BuilderSkillRepository builderSkillRepository) {
        this.builderSkillRepository = builderSkillRepository;
    }

    public BuilderSkill addSkill(AddSkillRequest request) {
        String skillName = request.getSkillName().trim();
        boolean exists = builderSkillRepository.existsByUserIdAndSkillNameIgnoreCase(
                request.getUserId(),
                skillName
        );

        if (exists) {
            throw new IllegalArgumentException("This skill is already added");
        }

        BuilderSkill skill = new BuilderSkill();
        skill.setUserId(request.getUserId());
        skill.setSkillName(skillName);

        return builderSkillRepository.save(skill);
    }

    /** Only the person who added a skill can remove it. */
    public void removeSkill(UUID skillId, UUID userId) {
        BuilderSkill skill = builderSkillRepository.findById(skillId)
                .orElseThrow(() -> new IllegalArgumentException("That skill isn't on your profile"));
        if (!skill.getUserId().equals(userId)) {
            throw new IllegalArgumentException("That skill isn't on your profile");
        }
        builderSkillRepository.delete(skill);
    }

    public List<BuilderSkill> getAllSkills() {
        return builderSkillRepository.findAll();
    }

    public List<BuilderSkill> getSkills(UUID userId) {
        return builderSkillRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}