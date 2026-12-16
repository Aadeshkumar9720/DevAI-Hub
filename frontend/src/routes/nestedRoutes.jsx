import { matchPath } from "react-router-dom";

import {
    getProjectSectionPath
} from "./projectRoutes";

export function parseResourceId(value) {

    const raw = String(value ?? "");

    if (!/^[1-9]\d*$/.test(raw)) {
        return null;
    }

    const id = Number(raw);

    return Number.isSafeInteger(id)
        ? id
        : null;
}

// ==========================================
// TASK ROUTES
// ==========================================

export function getTaskPath(
    projectId,
    taskId = null,
    mode = "list"
) {

    const base = getProjectSectionPath(
        projectId,
        "Tasks"
    );

    if (!base) {
        return null;
    }

    if (mode === "list") {
        return base;
    }

    if (mode === "create") {
        return `${base}/new`;
    }

    const id = parseResourceId(taskId);

    if (!id) {
        return null;
    }

    if (mode === "details") {
        return `${base}/${id}`;
    }

    if (mode === "edit") {
        return `${base}/${id}/edit`;
    }

    return null;
}

export function parseTaskRoute(
    pathname,
    projectId
) {

    const base = getTaskPath(projectId);

    if (!base) {
        return { mode: "invalid", taskId: null };
    }

    if (matchPath(base, pathname)) {
        return { mode: "list", taskId: null };
    }

    if (matchPath(`${base}/new`, pathname)) {
        return { mode: "create", taskId: null };
    }

    const editMatch = matchPath(
        `${base}/:taskId/edit`,
        pathname
    );

    if (editMatch) {

        const taskId = parseResourceId(
            editMatch.params.taskId
        );

        return {
            mode: taskId ? "edit" : "invalid",
            taskId
        };
    }

    const detailsMatch = matchPath(
        `${base}/:taskId`,
        pathname
    );

    if (detailsMatch) {

        const taskId = parseResourceId(
            detailsMatch.params.taskId
        );

        return {
            mode: taskId ? "details" : "invalid",
            taskId
        };
    }

    return { mode: "invalid", taskId: null };
}

// ==========================================
// SPRINT ROUTES
// ==========================================

export function getSprintPath(
    projectId,
    sprintId = null,
    mode = "list"
) {

    const base = getProjectSectionPath(
        projectId,
        "Sprints"
    );

    if (!base) {
        return null;
    }

    if (mode === "list") {
        return base;
    }

    if (mode === "create") {
        return `${base}/new`;
    }

    const id = parseResourceId(sprintId);

    if (!id) {
        return null;
    }

    if (mode === "kanban") {
        return `${base}/${id}/kanban`;
    }

    return null;
}

export function parseSprintRoute(
    pathname,
    projectId
) {

    const base = getSprintPath(projectId);

    if (!base) {
        return {
            mode: "invalid",
            sprintId: null
        };
    }

    if (matchPath(base, pathname)) {
        return {
            mode: "list",
            sprintId: null
        };
    }

    if (matchPath(`${base}/new`, pathname)) {
        return {
            mode: "create",
            sprintId: null
        };
    }

    const kanbanMatch = matchPath(
        `${base}/:sprintId/kanban`,
        pathname
    );

    if (kanbanMatch) {

        const sprintId = parseResourceId(
            kanbanMatch.params.sprintId
        );

        return {
            mode: sprintId ? "kanban" : "invalid",
            sprintId
        };
    }

    return {
        mode: "invalid",
        sprintId: null
    };
}

// ==========================================
// CHAT ROUTES
// ==========================================

export function getChatPath(
    projectId,
    conversationId = null
) {

    const base = getProjectSectionPath(
        projectId,
        "Chat"
    );

    if (!base) {
        return null;
    }

    if (conversationId === null) {
        return base;
    }

    const id = parseResourceId(conversationId);

    return id ? `${base}/${id}` : null;
}

export function parseChatRoute(
    pathname,
    projectId
) {

    const base = getChatPath(projectId);

    if (!base) {
        return {
            mode: "invalid",
            conversationId: null
        };
    }

    if (matchPath(base, pathname)) {
        return {
            mode: "list",
            conversationId: null
        };
    }

    const conversationMatch = matchPath(
        `${base}/:conversationId`,
        pathname
    );

    if (conversationMatch) {

        const conversationId = parseResourceId(
            conversationMatch.params.conversationId
        );

        return {
            mode: conversationId
                ? "conversation"
                : "invalid",
            conversationId
        };
    }

    return {
        mode: "invalid",
        conversationId: null
    };
}