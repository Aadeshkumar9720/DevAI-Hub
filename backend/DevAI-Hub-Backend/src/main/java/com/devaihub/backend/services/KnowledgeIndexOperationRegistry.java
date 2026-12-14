
package com.devaihub.backend.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class KnowledgeIndexOperationRegistry {

    private record OperationKey(
            Long projectId,
            Long documentId
    ) {
    }

    private final Set<OperationKey> activeOperations =
            ConcurrentHashMap.newKeySet();

    public void acquire(
            Long projectId,
            Long documentId
    ) {

        OperationKey key =
                new OperationKey(projectId, documentId);

        if (!activeOperations.add(key)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another document indexing or recovery "
                            + "operation is already in progress."
            );
        }
    }

    public void release(
            Long projectId,
            Long documentId
    ) {

        activeOperations.remove(
                new OperationKey(projectId, documentId)
        );
    }

    public boolean isActive(
            Long projectId,
            Long documentId
    ) {

        return activeOperations.contains(
                new OperationKey(projectId, documentId)
        );
    }
}
