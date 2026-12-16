import {
    useNavigate,
    useLocation,
    matchPath
} from "react-router-dom";
import {
    getProjectSection,
    getProjectSectionPath
} from "../routes/projectRoutes";
import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";
import { createNotificationSocket } from "../api/notificationSocket";

import Projects from "./Projects";
import ProjectDashboard from "./ProjectDashboard";
import ProjectNavigation from "../components/ProjectNavigation";
import Tasks from "./Tasks";
import Sprints from "./Sprints";
import Members from "./Members";
import Activity from "./Activity";
import Chat from "./Chat";
import Meetings from "./Meetings";
import Profile from "./Profile";
import Search from "./Search";
import GitHub from "./GitHub";
import AIAssistant from "./AIAssistant";
import AIProjectManager from "./AIProjectManager";
import AIMeetingAssistant from "./AIMeetingAssistant";
import KnowledgeBase from "./KnowledgeBase";


function Dashboard({ onLogout }) {



    const navigate = useNavigate();
    const location = useLocation();
    const projectMatch = matchPath(
        "/projects/:projectId/*",
        location.pathname
    );

    const rawProjectId = projectMatch?.params?.projectId;

    const parsedProjectId =
        rawProjectId && /^[1-9]\d*$/.test(rawProjectId)
            ? Number(rawProjectId)
            : null;

    const selectedProjectId =
        Number.isSafeInteger(parsedProjectId)
            ? parsedProjectId
            : null;
    const sectionSlug =
        projectMatch?.params?.["*"]
            ?.split("/")[0] || "overview";

    const activeSection =
        getProjectSection(sectionSlug);
    const showProfile =
        location.pathname === "/profile";

    const showSearch =
        location.pathname === "/search";

    const showAI =
        location.pathname === "/ai-assistant";

    const [notifications, setNotifications] =
        useState([]);

    useEffect(() => {
        const loadNotifications = async () => {
            try {
                const data =
                    await apiRequest("/api/notifications");

                setNotifications(data);
            } catch (error) {
                console.error(
                    "Failed to load notifications:",
                    error
                );
            }
        };

        loadNotifications();
    }, []);

    useEffect(() => {
        let client = null;


        const connectNotifications = async () => {
            try {
                const userId =
                    await apiRequest("/api/auth/me");

                console.log(
                    "Notification user ID:",
                    userId
                );

                const token =
                    localStorage.getItem("token");

                if (!token) {
                    console.error(
                        "JWT token not found"
                    );
                    return;
                }

                client =
                    createNotificationSocket(token);

                client.onConnect = () => {
                    console.log(
                        "Notification WebSocket connected"
                    );

                    client.subscribe(
                        `/topic/users/${userId}/notifications`,
                        (message) => {
                            const notification =
                                JSON.parse(message.body);

                            console.log(
                                "Real-time notification received:",
                                notification
                            );

                            setNotifications(
                                (previous) => [
                                    notification,
                                    ...previous
                                ]
                            );
                        }
                    );

                    console.log(
                        "Subscribed to user notifications:",
                        userId
                    );
                };

                client.onStompError = (
                    frame
                ) => {
                    console.error(
                        "Notification STOMP error:",
                        frame.headers["message"]
                    );
                };

                client.onWebSocketError = (
                    error
                ) => {
                    console.error(
                        "Notification WebSocket error:",
                        error
                    );
                };

                client.activate();
            } catch (error) {
                console.error(
                    "Notification connection error:",
                    error
                );
            }
        };

        connectNotifications();

        return () => {
            if (client) {
                client.deactivate();
            }
        };
    }, []);

    const handleOpenProfile = () => {
        navigate("/profile");
    };

    const handleOpenSearch = () => {
        navigate("/search");
    };

    const handleBackToDashboard = () => {
        navigate("/dashboard");
    };

    const handleProjectSelect = (projectId) => {

        const path = getProjectSectionPath(
            projectId,
            "Overview"
        );

        if (path) {
            navigate(path);
        }
    };

    const handleBackToProjects = () => {
        navigate("/projects");
    };

    const handleOpenAI = () => {
        navigate("/ai-assistant");
    };

    const handleSectionChange = (sectionName) => {

        if (!selectedProjectId) {
            return;
        }

        const path = getProjectSectionPath(
            selectedProjectId,
            sectionName
        );

        if (path && path !== location.pathname) {
            navigate(path);
        }
    };
    return (
        <div
            style={{
                minHeight: "100vh",
                backgroundColor: "#f5f5f5"
            }}
        >
            {/* Header */}
            <header
                style={{
                    borderBottom: "1px solid #ccc",
                    backgroundColor: "#ffffff",
                    padding: "18px 28px"
                }}
            >
                <div
                    style={{
                        maxWidth: "1200px",
                        margin: "0 auto",
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                        gap: "20px",
                        flexWrap: "wrap"
                    }}
                >
                    <div>
                        <h1
                            style={{
                                margin: "0 0 5px 0",
                                fontSize: "26px"
                            }}
                        >
                            DevAI Hub
                        </h1>

                        <p
                            style={{
                                margin: "0",
                                fontSize: "13px",
                                color: "#666"
                            }}
                        >
                            Collaborative Software
                            Engineering Workspace
                        </p>
                    </div>

                    <div
                        style={{
                            display: "flex",
                            gap: "8px",
                            flexWrap: "wrap"
                        }}
                    >
                        <button
                            onClick={handleOpenProfile}
                            style={{
                                padding: "9px 14px",
                                cursor: "pointer"
                            }}
                        >
                            My Profile
                        </button>

                        <button
                            onClick={handleOpenSearch}
                            style={{
                                padding: "9px 14px",
                                cursor: "pointer"
                            }}
                        >
                            Search
                        </button>

                        <button
                            onClick={onLogout}
                            style={{
                                padding: "9px 14px",
                                cursor: "pointer"
                            }}
                        >
                            Logout
                        </button>

                        <button
                            onClick={handleOpenAI}
                            style={{
                                padding: "8px 14px",
                                cursor: "pointer",
                            }}
                        >
                            AI Assistant
                        </button>

                    </div>
                </div>
            </header>

            {/* Main */}
            <main
                style={{
                    maxWidth: "1200px",
                    margin: "0 auto",
                    padding: "28px 20px 40px"
                }}
            >
                {/* Notification Panel */}
                <div
                    style={{
                        marginBottom: "24px",
                        padding: "16px 18px",
                        border: "1px solid #ccc",
                        borderRadius: "8px",
                        backgroundColor: "#ffffff"
                    }}
                >
                    <div
                        style={{
                            display: "flex",
                            justifyContent: "space-between",
                            alignItems: "center",
                            gap: "12px",
                            flexWrap: "wrap"
                        }}
                    >
                        <div>
                            <strong>
                                Notifications
                            </strong>

                            <span
                                style={{
                                    marginLeft: "8px",
                                    fontSize: "13px",
                                    color: "#666"
                                }}
                            >
                                {notifications.length}
                            </span>
                        </div>

                        {notifications.length > 0 && (
                            <button
                                onClick={() =>
                                    setNotifications([])
                                }
                                style={{
                                    padding: "5px 10px",
                                    cursor: "pointer"
                                }}
                            >
                                Clear
                            </button>
                        )}
                    </div>

                    {notifications.length === 0 ? (
                        <p
                            style={{
                                margin: "12px 0 0 0",
                                color: "#666"
                            }}
                        >
                            No new notifications.
                        </p>
                    ) : (
                        <ul
                            style={{
                                margin: "14px 0 0 0",
                                paddingLeft: "20px"
                            }}
                        >
                            {notifications.map(
                                (notification) => (
                                    <li
                                        key={
                                            notification.id
                                        }
                                        onClick={async () => {
                                            try {
                                                await apiRequest(
                                                    `/api/notifications/${notification.id}/read`,
                                                    {
                                                        method:
                                                            "PATCH"
                                                    }
                                                );

                                                setNotifications(
                                                    (
                                                        previous
                                                    ) =>
                                                        previous.filter(
                                                            (
                                                                item
                                                            ) =>
                                                                item.id !==
                                                                notification.id
                                                        )
                                                );
                                            } catch (
                                                error
                                                ) {
                                                console.error(
                                                    "Failed to mark notification as read:",
                                                    error
                                                );
                                            }
                                        }}
                                        style={{
                                            cursor: "pointer",
                                            marginBottom:
                                                "8px",
                                            padding: "8px",
                                            borderBottom:
                                                "1px solid #eee"
                                        }}
                                    >
                                        {notification.message ||
                                            JSON.stringify(
                                                notification
                                            )}
                                    </li>
                                )
                            )}
                        </ul>
                    )}
                </div>

                {/* Profile */}
                {showProfile && (
                    <section>
                        <div
                            style={{
                                marginBottom: "20px"
                            }}
                        >
                            <button
                                onClick={
                                    handleBackToDashboard
                                }
                                style={{
                                    padding: "8px 14px",
                                    cursor: "pointer"
                                }}
                            >
                                ← Back to Dashboard
                            </button>
                        </div>

                        <div
                            style={{
                                padding: "22px",
                                border: "1px solid #ccc",
                                borderRadius: "8px",
                                backgroundColor:
                                    "#ffffff"
                            }}
                        >
                            <Profile
                                onLogout={onLogout}
                            />
                        </div>
                    </section>
                )}

                {/* Search */}
                {showSearch &&
                    !showProfile &&
                    !selectedProjectId && (
                        <section>
                            <div
                                style={{
                                    marginBottom: "20px"
                                }}
                            >
                                <button
                                    onClick={
                                        handleBackToDashboard
                                    }
                                    style={{
                                        padding: "8px 14px",
                                        cursor: "pointer"
                                    }}
                                >
                                    ← Back to Dashboard
                                </button>
                            </div>

                            <div
                                style={{
                                    padding: "22px",
                                    border:
                                        "1px solid #ccc",
                                    borderRadius: "8px",
                                    backgroundColor:
                                        "#ffffff"
                                }}
                            >
                                <Search />
                            </div>
                        </section>
                    )}
                {/* AI Assistant */}
                {showAI &&
                    !showProfile &&
                    !showSearch &&
                    !selectedProjectId && (
                        <section>
                            <div
                                style={{
                                    marginBottom: "20px"
                                }}
                            >
                                <button
                                    onClick={handleBackToDashboard}
                                    style={{
                                        padding: "8px 14px",
                                        cursor: "pointer"
                                    }}
                                >
                                    ← Back to Dashboard
                                </button>
                            </div>

                            <div
                                style={{
                                    padding: "22px",
                                    border: "1px solid #ccc",
                                    borderRadius: "8px",
                                    backgroundColor: "#ffffff"
                                }}
                            >
                                <AIAssistant />
                            </div>
                        </section>
                    )}
                {/* Main Dashboard */}
                {!showProfile &&
                    !showSearch &&
                    !showAI &&
                    !selectedProjectId && (
                        <section>
                            <div
                                style={{
                                    marginBottom: "24px"
                                }}
                            >
                                <h2
                                    style={{
                                        margin:
                                            "0 0 8px 0"
                                    }}
                                >
                                    Welcome to DevAI Hub
                                </h2>

                                <p
                                    style={{
                                        margin: "0",
                                        color: "#666"
                                    }}
                                >
                                    Manage your projects,
                                    tasks, sprints,
                                    communication and
                                    meetings from one
                                    workspace.
                                </p>
                            </div>

                            {/* Modules */}
                            <div
                                style={{
                                    padding: "18px",
                                    marginBottom: "24px",
                                    border:
                                        "1px solid #ccc",
                                    borderRadius: "8px",
                                    backgroundColor:
                                        "#ffffff"
                                }}
                            >
                                <h3
                                    style={{
                                        margin:
                                            "0 0 14px 0"
                                    }}
                                >
                                    Modules
                                </h3>

                                <div
                                    style={{
                                        display: "grid",
                                        gridTemplateColumns:
                                            "repeat(auto-fit, minmax(160px, 1fr))",
                                        gap: "10px"
                                    }}
                                >
                                    {[
                                        "Projects",
                                        "Tasks",
                                        "Sprints",
                                        "Members",
                                        "Activity",
                                        "Chat",
                                        "Meetings"
                                    ].map(
                                        (module) => (
                                            <div
                                                key={
                                                    module
                                                }
                                                style={{
                                                    padding:
                                                        "12px",
                                                    border:
                                                        "1px solid #ddd",
                                                    borderRadius:
                                                        "6px",
                                                    backgroundColor:
                                                        "#fafafa"
                                                }}
                                            >
                                                {module}
                                            </div>
                                        )
                                    )}
                                </div>
                            </div>

                            {/* Projects */}
                            <div
                                style={{
                                    padding: "22px",
                                    border:
                                        "1px solid #ccc",
                                    borderRadius: "8px",
                                    backgroundColor:
                                        "#ffffff"
                                }}
                            >
                                <h2
                                    style={{
                                        margin:
                                            "0 0 18px 0"
                                    }}
                                >
                                    My Projects
                                </h2>

                                <Projects
                                    onProjectSelect={
                                        handleProjectSelect
                                    }
                                />
                            </div>
                        </section>
                    )}

                {/* Project Workspace */}
                {!showProfile &&
                    !showSearch &&
                    !showAI &&
                    selectedProjectId && (
                        <section key={selectedProjectId}>
                            <div
                                style={{
                                    marginBottom: "20px",
                                    padding: "18px",
                                    border:
                                        "1px solid #ccc",
                                    borderRadius: "8px",
                                    backgroundColor:
                                        "#ffffff"
                                }}
                            >
                                <button
                                    onClick={
                                        handleBackToProjects
                                    }
                                    style={{
                                        padding:
                                            "8px 14px",
                                        marginBottom:
                                            "16px",
                                        cursor:
                                            "pointer"
                                    }}
                                >
                                    ← Back to Projects
                                </button>

                                <h2
                                    style={{
                                        margin:
                                            "0 0 6px 0"
                                    }}
                                >
                                    Project Workspace
                                </h2>

                                <p
                                    style={{
                                        margin: "0",
                                        color: "#666",
                                        fontSize: "14px"
                                    }}
                                >
                                    Project #
                                    {
                                        selectedProjectId
                                    }
                                </p>
                            </div>

                            {/* Navigation */}
                            <div
                                style={{
                                    padding: "14px",
                                    marginBottom: "20px",
                                    border:
                                        "1px solid #ccc",
                                    borderRadius: "8px",
                                    backgroundColor:
                                        "#ffffff",
                                    overflowX: "auto"
                                }}
                            >
                                <ProjectNavigation
                                    activeSection={activeSection}
                                    setActiveSection={handleSectionChange}
                                />
                            </div>

                            {/* Module Content */}
                            <div
                                style={{
                                    padding: "22px",
                                    border:
                                        "1px solid #ccc",
                                    borderRadius: "8px",
                                    backgroundColor:
                                        "#ffffff"
                                }}
                            >
                                {!activeSection && (
                                    <div style={{ padding: "20px" }}>

                                        <h2>Project section not found</h2>

                                        <p>
                                            The requested project section does not exist.
                                        </p>

                                        <button
                                            onClick={() =>
                                                handleSectionChange("Overview")
                                            }
                                        >
                                            Back to Overview
                                        </button>

                                    </div>
                                )}
                                {activeSection ===
                                    "Overview" && (
                                        <ProjectDashboard
                                            projectId={
                                                selectedProjectId
                                            }
                                        />
                                    )}

                                {activeSection ===
                                    "Tasks" && (
                                        <Tasks
                                            projectId={
                                                selectedProjectId
                                            }
                                        />
                                    )}

                                {activeSection ===
                                    "Sprints" && (
                                        <Sprints
                                            projectId={
                                                selectedProjectId
                                            }
                                        />
                                    )}

                                {activeSection ===
                                    "Members" && (
                                        <Members
                                            projectId={
                                                selectedProjectId
                                            }
                                        />
                                    )}

                                {activeSection ===
                                    "Activity" && (
                                        <Activity
                                            projectId={
                                                selectedProjectId
                                            }
                                        />
                                    )}

                                {activeSection ===
                                    "Chat" && (
                                        <Chat
                                            projectId={
                                                selectedProjectId
                                            }
                                        />
                                    )}
                                {activeSection === "GitHub" && (
                                    <GitHub projectId={selectedProjectId} />
                                )}

                                {activeSection ===
                                    "Meetings" && (
                                        <Meetings
                                            projectId={
                                                selectedProjectId
                                            }
                                        />
                                    )}
                                {activeSection === "AI Project Manager" && (
                                    <AIProjectManager
                                        key={selectedProjectId}
                                        projectId={selectedProjectId}
                                    />
                                )}
                                {activeSection === "AI Meeting Assistant" && (
                                    <AIMeetingAssistant
                                        key={selectedProjectId}
                                        projectId={selectedProjectId}
                                    />
                                )}
                                {activeSection === "Knowledge Base" && (
                                    <KnowledgeBase
                                        key={selectedProjectId}
                                        projectId={selectedProjectId}
                                    />
                                )}
                            </div>
                        </section>
                    )}
            </main>

            {/* Footer */}
            <footer
                style={{
                    borderTop: "1px solid #ccc",
                    backgroundColor: "#ffffff",
                    padding: "16px 20px",
                    textAlign: "center",
                    fontSize: "13px",
                    color: "#666"
                }}
            >
                DevAI Hub — Collaborative Software
                Engineering Platform
            </footer>
        </div>
    );
}

export default Dashboard;