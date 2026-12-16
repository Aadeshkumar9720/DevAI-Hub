
import {
    useEffect,
    useState,
    useCallback,
    useRef
} from "react";

import {
    useNavigate,
    useLocation
} from "react-router-dom";

import { apiRequest } from "../api/api";

import CreateSprint from "./CreateSprint";
import SprintKanban from "./SprintKanban";

import {
    getSprintPath,
    parseSprintRoute
} from "../routes/nestedRoutes";

function Sprints({ projectId }) {

    const navigate = useNavigate();
    const location = useLocation();

    const route = parseSprintRoute(
        location.pathname,
        projectId
    );

    const { mode, sprintId } = route;

    const [sprints, setSprints] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);

    const mounted = useRef(false);
    const currentPath = useRef(location.pathname);
    const activeRequest = useRef(null);

    useEffect(() => {
        currentPath.current = location.pathname;
    }, [location.pathname]);

    // ======================================
    // LOAD SPRINTS
    // ======================================

    const loadSprints = useCallback(async () => {

        activeRequest.current?.abort();

        const controller = new AbortController();

        activeRequest.current = controller;

        try {

            setLoading(true);
            setError("");

            const data = await apiRequest(
                `/api/projects/${projectId}/sprints`,
                {
                    signal: controller.signal
                }
            );

            if (
                mounted.current &&
                !controller.signal.aborted
            ) {
                setSprints(data);
            }

        } catch (error) {

            if (
                mounted.current &&
                !controller.signal.aborted
            ) {
                setError(error.message);
            }

        } finally {

            if (
                mounted.current &&
                !controller.signal.aborted
            ) {
                setLoading(false);
            }

            if (
                activeRequest.current === controller
            ) {
                activeRequest.current = null;
            }
        }

    }, [projectId]);

    useEffect(() => {

        mounted.current = true;

        loadSprints();

        return () => {

            mounted.current = false;

            activeRequest.current?.abort();
        };

    }, [loadSprints]);

    // ======================================
    // NAVIGATION
    // ======================================

    const openSprintList = () => {

        navigate(
            getSprintPath(projectId)
        );
    };

    const openCreateSprint = () => {

        navigate(
            getSprintPath(
                projectId,
                null,
                "create"
            )
        );
    };

    const openKanban = (id) => {

        const path = getSprintPath(
            projectId,
            id,
            "kanban"
        );

        if (path) {
            navigate(path);
        }
    };

    // ======================================
    // CREATE SPRINT CALLBACK
    // ======================================

    const handleSprintCreated = () => {

        if (!mounted.current) {
            return;
        }

        loadSprints();

        if (
            currentPath.current ===
            location.pathname
        ) {

            navigate(
                getSprintPath(projectId),
                { replace: true }
            );
        }
    };

    // ======================================
    // UPDATE SPRINT STATUS
    // ======================================

    const handleStatusChange = async (
        id,
        status
    ) => {

        if (busy) {
            return;
        }

        setBusy(true);
        setError("");

        try {

            await apiRequest(
                `/api/projects/${projectId}/sprints/${id}/status`,
                {
                    method: "PATCH",
                    body: JSON.stringify({
                        status: status
                    })
                }
            );

            if (mounted.current) {
                await loadSprints();
            }

        } catch (error) {

            if (mounted.current) {
                setError(error.message);
            }

        } finally {

            if (mounted.current) {
                setBusy(false);
            }
        }
    };

    // ======================================
    // RESOURCE VALIDATION
    // ======================================

    const selectedSprint = sprints.find(
        (sprint) =>
            Number(sprint.id) === sprintId
    );

    // ======================================
    // INVALID ROUTE
    // ======================================

    if (mode === "invalid") {

        return (
            <div>

                <h2>Invalid sprint route</h2>

                <p>
                    The requested sprint URL is invalid.
                </p>

                <button onClick={openSprintList}>
                    Back to Sprints
                </button>

            </div>
        );
    }

    // ======================================
    // LOADING STATE
    // ======================================

    if (loading) {

        return <p>Loading sprints...</p>;
    }

    // ======================================
    // CREATE SPRINT PAGE
    // ======================================

    if (mode === "create") {

        return (
            <div>

                <button
                    onClick={openSprintList}
                    style={{
                        marginBottom: "20px"
                    }}
                >
                    Back to Sprints
                </button>

                <CreateSprint
                    projectId={projectId}
                    onSprintCreated={handleSprintCreated}
                />

            </div>
        );
    }

    // ======================================
    // KANBAN RESOURCE ACCESS CHECK
    // ======================================

    if (
        mode === "kanban" &&
        (error || !selectedSprint)
    ) {

        return (
            <div>

                <h2>Sprint unavailable</h2>

                <p>
                    {error ||
                        "The sprint does not exist or you do not have access to it."}
                </p>

                <button onClick={openSprintList}>
                    Back to Sprints
                </button>

                <button
                    onClick={loadSprints}
                    style={{
                        marginLeft: "8px"
                    }}
                >
                    Retry
                </button>

            </div>
        );
    }

    // ======================================
    // SPRINT KANBAN PAGE
    // ======================================

    if (mode === "kanban") {

        return (
            <div>

                <button
                    onClick={openSprintList}
                    style={{
                        marginBottom: "20px"
                    }}
                >
                    Back to Sprints
                </button>

                <h2>{selectedSprint.name}</h2>

                <p>
                    Goal: {
                    selectedSprint.goal ||
                    "No goal"
                }
                </p>

                <p>
                    Status: {selectedSprint.status}
                </p>

                <p>
                    Start Date: {
                    selectedSprint.startDate
                }
                </p>

                <p>
                    End Date: {
                    selectedSprint.endDate
                }
                </p>

                <hr />

                <SprintKanban
                    key={`${projectId}-${sprintId}`}
                    projectId={projectId}
                    sprintId={sprintId}
                />

            </div>
        );
    }

    // ======================================
    // SPRINT LIST PAGE
    // ======================================

    return (
        <div>

            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    marginBottom: "20px"
                }}
            >

                <h2>Sprints</h2>

                <button onClick={openCreateSprint}>
                    + Create Sprint
                </button>

            </div>

            {error && (
                <div>

                    <p style={{ color: "red" }}>
                        {error}
                    </p>

                    <button
                        onClick={loadSprints}
                        disabled={busy}
                    >
                        Retry
                    </button>

                </div>
            )}

            {sprints.length === 0 ? (

                !error && <p>No sprints found.</p>

            ) : (

                sprints.map((sprint) => (

                    <div key={sprint.id}>

                        <h3>{sprint.name}</h3>

                        <p>
                            Goal: {
                            sprint.goal || "No goal"
                        }
                        </p>

                        <select
                            value={sprint.status}
                            disabled={busy}
                            onChange={(event) =>
                                handleStatusChange(
                                    sprint.id,
                                    event.target.value
                                )
                            }
                        >

                            <option value="PLANNED">
                                PLANNED
                            </option>

                            <option value="ACTIVE">
                                ACTIVE
                            </option>

                            <option value="COMPLETED">
                                COMPLETED
                            </option>

                            <option value="CANCELLED">
                                CANCELLED
                            </option>

                        </select>

                        <p>
                            Start Date: {
                            sprint.startDate
                        }
                        </p>

                        <p>
                            End Date: {
                            sprint.endDate
                        }
                        </p>

                        <button
                            onClick={() =>
                                openKanban(sprint.id)
                            }
                        >
                            View Kanban
                        </button>

                        <hr />

                    </div>
                ))
            )}

        </div>
    );
}

export default Sprints;
