package com.taskmanager.task_manager.repositories;

import com.taskmanager.task_manager.enums.TaskPriority;
import com.taskmanager.task_manager.enums.TaskStatus;
import com.taskmanager.task_manager.models.TaskModel;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/*
 * Builds predicates dynamically to avoid "could not determine data type of parameter $N"
 * errors that PostgreSQL raises when null is passed to typed parameters in JPQL.
 * Only non-null filters become predicates, so the query never includes null typed params.
 */
public class TaskSpecification {

    private TaskSpecification() {}

    public static Specification<TaskModel> filter(UUID projectId,
                                                   TaskStatus status,
                                                   TaskPriority priority,
                                                   UUID assigneeId,
                                                   LocalDateTime dueDateFrom,
                                                   LocalDateTime dueDateTo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("project").get("projectId"), projectId));

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (assigneeId != null) {
                predicates.add(cb.equal(root.get("assignee").get("userId"), assigneeId));
            }
            if (dueDateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dueDate"), dueDateFrom));
            }
            if (dueDateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dueDate"), dueDateTo));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
