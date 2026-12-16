export const PROJECT_SECTIONS = Object.freeze({
    "Overview": "overview",
    "Tasks": "tasks",
    "Sprints": "sprints",
    "Members": "members",
    "Activity": "activity",
    "Chat": "chat",
    "GitHub": "github",
    "Meetings": "meetings",
    "AI Project Manager": "ai-project-manager",
    "AI Meeting Assistant": "ai-meeting-assistant",
    "Knowledge Base": "knowledge-base"
});

export function getProjectSection(sectionSlug) {

    const entry = Object.entries(PROJECT_SECTIONS)
        .find(([, slug]) => slug === sectionSlug);

    return entry ? entry[0] : null;
}

export function getProjectSectionPath(
    projectId,
    sectionName
) {

    const id = Number(projectId);

    if (!Number.isSafeInteger(id) || id <= 0) {
        return null;
    }

    if (!Object.hasOwn(PROJECT_SECTIONS, sectionName)) {
        return null;
    }

    const slug = PROJECT_SECTIONS[sectionName];

    return `/projects/${id}/${slug}`;
}