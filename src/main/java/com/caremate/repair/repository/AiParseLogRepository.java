package com.caremate.repair.repository;

import com.caremate.repair.entity.AiParseLog;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AiParseLogRepository extends MongoRepository<AiParseLog, String> {
}
