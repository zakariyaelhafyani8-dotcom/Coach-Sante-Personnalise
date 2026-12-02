package com.gymtracker.program;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ProgramEditingService {

    private final ProgramService programService;
    private final ProgramVersionRepository versionRepository;
    private final WorkoutProgramRepository programRepository;
    private final ProgramAdaptationHistoryRepository adaptationRepository;
    private final ProgramEditValidator validator;
    private final ObjectMapper objectMapper;

    public ProgramEditingService(ProgramService programService,
                                 ProgramVersionRepository versionRepository,
                                 WorkoutProgramRepository programRepository,
                                 ProgramAdaptationHistoryRepository adaptationRepository,
                                 ProgramEditValidator validator,
                                 ObjectMapper objectMapper) {
        this.programService = programService;
        this.versionRepository = versionRepository;
        this.programRepository = programRepository;
        this.adaptationRepository = adaptationRepository;
        this.validator = validator;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ProgramEditDtos.ProgramEditPreviewDto previewEdit(User user,
                                                             Long programId,
                                                             ProgramEditDtos.ProgramEditRequest request) {
        WorkoutProgram program = programService.requireOwnedProgram(user, programId);
        ProgramVersion base = requireEditableBase(program, request);
        ProgramEditValidator.ValidationResult result = validator.validate(program, base, request, user);
        return toPreview(program, result);
    }

    @Transactional
    public ProgramDtos.ProgramDto saveEdit(User user,
                                           Long programId,
                                           ProgramEditDtos.ProgramEditRequest request) {
        WorkoutProgram program = programService.requireOwnedProgramForUpdate(user, programId);
        ProgramVersion base = requireEditableBase(program, request);
        ProgramEditValidator.ValidationResult result = validator.validate(program, base, request, user);
        if (!result.valid()) {
            throw new ProgramEditValidationException("Program edit validation failed", result.errors());
        }

        ProgramVersion proposed = result.proposedVersion();
        int baseNumber = base.getVersionNumber();
        proposed.setProgram(program);
        String notes = request.getNotes() != null ? request.getNotes().trim() : "";
        proposed.setNotes(notes.isEmpty()
                ? "User edit saved from version " + baseNumber
                : notes);
        versionRepository.save(proposed);

        program.setCurrentVersionNumber(proposed.getVersionNumber());
        program.setDaysPerWeek(proposed.getDays().size());
        programRepository.save(program);

        ProgramAdaptationHistory history = new ProgramAdaptationHistory();
        history.setProgram(program);
        history.setFromVersion(base);
        history.setToVersion(proposed);
        history.setOrigin("USER_EDIT");
        history.setReason(notes.isEmpty() ? "User edited the program." : "User edit: " + notes);
        history.setChangesJson(writeJson(changeSummary(base, proposed, result, notes)));
        adaptationRepository.save(history);

        return programService.toProgramDto(program, true);
    }

    private ProgramVersion requireEditableBase(WorkoutProgram program,
                                               ProgramEditDtos.ProgramEditRequest request) {
        if (request == null || request.getBaseVersionNumber() == null) {
            throw new ProgramVersionConflictException("baseVersionNumber is required to edit a program");
        }
        if (!Objects.equals(program.getCurrentVersionNumber(), request.getBaseVersionNumber())) {
            throw new ProgramVersionConflictException(
                    "The program changed since this edit was prepared. Reload it and try again.");
        }
        return versionRepository.findByProgramIdAndVersionNumber(program.getId(), request.getBaseVersionNumber())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Current program version not found: " + request.getBaseVersionNumber()));
    }

    private ProgramEditDtos.ProgramEditPreviewDto toPreview(WorkoutProgram program,
                                                            ProgramEditValidator.ValidationResult result) {
        ProgramEditDtos.ProgramEditPreviewDto dto = new ProgramEditDtos.ProgramEditPreviewDto();
        dto.setValid(result.valid());
        dto.setBaseVersionNumber(program.getCurrentVersionNumber());
        dto.setProposedVersionNumber(result.proposedVersion().getVersionNumber());
        dto.setErrors(result.errors());
        dto.setWarnings(result.warnings());
        dto.setWeeklyVolumeSets(result.weeklyVolumeSets());
        dto.setEstimatedDurationMinutes(result.estimatedDurationMinutes());
        dto.setDiff(result.diff());
        return dto;
    }

    private Map<String, Object> changeSummary(ProgramVersion base,
                                              ProgramVersion proposed,
                                              ProgramEditValidator.ValidationResult result,
                                              String notes) {
        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("origin", "USER_EDIT");
        changes.put("baseVersionNumber", base.getVersionNumber());
        changes.put("newVersionNumber", proposed.getVersionNumber());
        changes.put("notes", notes);
        changes.put("diff", result.diff());
        changes.put("weeklyVolumeBefore", ProgramMetrics.weeklyVolume(base));
        changes.put("weeklyVolumeAfter", result.weeklyVolumeSets());
        return changes;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value != null ? value : Map.of());
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private List<ProgramEditDtos.ProgramEditIssue> safeList(List<ProgramEditDtos.ProgramEditIssue> values) {
        return values != null ? values : List.of();
    }
}
