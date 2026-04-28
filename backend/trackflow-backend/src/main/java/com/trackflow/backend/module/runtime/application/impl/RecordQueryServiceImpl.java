package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.module.runtime.application.RecordQueryService;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordFieldValueRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.RecordStatusRepository;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Default query service implementation for generic runtime records.
 */
@Service
public class RecordQueryServiceImpl implements RecordQueryService {

    private final RecordRepository recordRepository;
    private final RecordFieldValueRepository recordFieldValueRepository;
    private final RecordStatusRepository recordStatusRepository;

    public RecordQueryServiceImpl(
            RecordRepository recordRepository,
            RecordFieldValueRepository recordFieldValueRepository,
            RecordStatusRepository recordStatusRepository
    ) {
        this.recordRepository = recordRepository;
        this.recordFieldValueRepository = recordFieldValueRepository;
        this.recordStatusRepository = recordStatusRepository;
    }

    @Override
    public List<RecordListItemResponse> listRecords(String workspaceId, String moduleInstanceId, String recordType) {
        List<RecordEntity> records = recordRepository
                .findByWorkspaceIdAndModuleInstanceIdAndRecordTypeAndDeletedFalseOrderByUpdatedAtDescCreatedAtDesc(
                        workspaceId,
                        moduleInstanceId,
                        recordType
                );

        List<String> recordIds = records.stream().map(RecordEntity::getId).toList();
        Map<String, Map<String, String>> fieldMapByRecordId = groupFields(recordIds);
        Map<String, String> latestStatusByRecordId = groupLatestStatus(recordIds);

        return records.stream()
                .map(record -> new RecordListItemResponse(
                        record.getId(),
                        record.getPublicId(),
                        record.getTitle(),
                        record.getRecordType(),
                        latestStatusByRecordId.get(record.getId()),
                        record.getCreatedAt(),
                        record.getUpdatedAt(),
                        fieldMapByRecordId.getOrDefault(record.getId(), Map.of())
                ))
                .toList();
    }

    private Map<String, Map<String, String>> groupFields(List<String> recordIds) {
        if (recordIds.isEmpty()) {
            return Map.of();
        }

        Map<String, Map<String, String>> fieldMap = new HashMap<>();
        for (RecordFieldValueEntity fieldValue : recordFieldValueRepository.findByRecordIdIn(recordIds)) {
            fieldMap.computeIfAbsent(fieldValue.getRecordId(), ignored -> new LinkedHashMap<>())
                    .put(fieldValue.getFieldName(), fieldValue.getFieldValue());
        }
        return fieldMap;
    }

    private Map<String, String> groupLatestStatus(List<String> recordIds) {
        if (recordIds.isEmpty()) {
            return Map.of();
        }

        return recordStatusRepository.findByRecordIdInOrderByChangedAtDesc(recordIds).stream()
                .collect(Collectors.toMap(
                        RecordStatusEntity::getRecordId,
                        RecordStatusEntity::getStatus,
                        (existing, ignored) -> existing,
                        LinkedHashMap::new
                ));
    }
}
