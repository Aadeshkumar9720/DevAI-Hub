function ProjectNavigation({ activeSection, setActiveSection }) {
    return (
        <nav
            style={{
                display: "flex",
                gap: "8px",
                marginBottom: "24px",
                flexWrap: "wrap"
            }}
        >
            <button
                onClick={() => setActiveSection("Overview")}
                disabled={activeSection === "Overview"}
                style={{
                    fontWeight:
                        activeSection === "Overview"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Overview"
                            ? "default"
                            : "pointer"
                }}
            >
                Overview
            </button>

            <button
                onClick={() => setActiveSection("Tasks")}
                disabled={activeSection === "Tasks"}
                style={{
                    fontWeight:
                        activeSection === "Tasks"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Tasks"
                            ? "default"
                            : "pointer"
                }}
            >
                Tasks
            </button>

            <button
                onClick={() => setActiveSection("Sprints")}
                disabled={activeSection === "Sprints"}
                style={{
                    fontWeight:
                        activeSection === "Sprints"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Sprints"
                            ? "default"
                            : "pointer"
                }}
            >
                Sprints
            </button>

            <button
                onClick={() => setActiveSection("Members")}
                disabled={activeSection === "Members"}
                style={{
                    fontWeight:
                        activeSection === "Members"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Members"
                            ? "default"
                            : "pointer"
                }}
            >
                Members
            </button>

            <button
                onClick={() => setActiveSection("Activity")}
                disabled={activeSection === "Activity"}
                style={{
                    fontWeight:
                        activeSection === "Activity"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Activity"
                            ? "default"
                            : "pointer"
                }}
            >
                Activity
            </button>

            <button
                onClick={() => setActiveSection("Chat")}
                disabled={activeSection === "Chat"}
                style={{
                    fontWeight:
                        activeSection === "Chat"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Chat"
                            ? "default"
                            : "pointer"
                }}
            >
                Chat
            </button>

            <button
                onClick={() => setActiveSection("GitHub")}
                disabled={activeSection === "GitHub"}
                style={{
                    fontWeight:
                        activeSection === "GitHub"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "GitHub"
                            ? "default"
                            : "pointer"
                }}
            >
                GitHub
            </button>

            <button
                onClick={() => setActiveSection("Meetings")}
                disabled={activeSection === "Meetings"}
                style={{
                    fontWeight:
                        activeSection === "Meetings"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Meetings"
                            ? "default"
                            : "pointer"
                }}
            >
                Meetings
            </button>
            <button
                onClick={() => setActiveSection("AI Project Manager")}
                disabled={activeSection === "AI Project Manager"}
                style={{
                    fontWeight:
                        activeSection === "AI Project Manager"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "AI Project Manager"
                            ? "default"
                            : "pointer"
                }}
            >
                AI Project Manager
            </button>
            <button
                onClick={() => setActiveSection("AI Meeting Assistant")}
                disabled={activeSection === "AI Meeting Assistant"}
                style={{
                    fontWeight:
                        activeSection === "AI Meeting Assistant"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "AI Meeting Assistant"
                            ? "default"
                            : "pointer"
                }}
            >
                AI Meeting Assistant
            </button>
            <button
                onClick={() => setActiveSection("Knowledge Base")}
                disabled={activeSection === "Knowledge Base"}
                style={{
                    fontWeight:
                        activeSection === "Knowledge Base"
                            ? "bold"
                            : "normal",
                    padding: "8px 12px",
                    cursor:
                        activeSection === "Knowledge Base"
                            ? "default"
                            : "pointer"
                }}
            >
                Knowledge Base
            </button>
        </nav>
    );
}

export default ProjectNavigation;