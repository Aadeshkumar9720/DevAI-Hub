import { apiRequest } from "../api/api";
import { useEffect, useRef, useState } from "react";
import { createWebRTCSocket } from "../api/webrtcSocket";
import {
    useQueryNavigation,
    readIdParam
} from "../routes/queryParams";

const ICE_SERVERS = {
    iceServers: [
        {
            urls: "stun:stun.l.google.com:19302"
        }
    ]
};

// A project change must unmount the old workspace and clean up any active call.
function Meetings({ projectId }) {
    return <MeetingsWorkspace key={projectId} projectId={projectId} />;
}

function MeetingsWorkspace({ projectId }) {
    const { params, updateParams } = useQueryNavigation();

    // URL selection is navigation state only. It must never start media.
    const requestedMeetingId = readIdParam(params, "meetingId");
    const hasMeetingParam = params.has("meetingId");
    const invalidMeetingId = hasMeetingParam && requestedMeetingId === null;

    const [meetings, setMeetings] = useState([]);
    const [meetingsLoadStatus, setMeetingsLoadStatus] = useState("loading");
    const [error, setError] = useState("");

    const selectedMeeting = meetingsLoadStatus === "loaded" &&
    requestedMeetingId !== null
        ? meetings.find((meeting) =>
        Number(meeting.id) === Number(requestedMeetingId)
    ) || null
        : null;

    const unavailableMeeting = meetingsLoadStatus === "loaded" &&
        requestedMeetingId !== null && !selectedMeeting;

    const [title, setTitle] = useState("");
    const [description, setDescription] = useState("");
    const [scheduledAt, setScheduledAt] = useState("");

    const [activeMeetingId, setActiveMeetingId] =
        useState(null);

    const [inMeeting, setInMeeting] =
        useState(false);

    const [webRTCSocketConnected, setWebRTCSocketConnected] =
        useState(false);

    const [peerStatus, setPeerStatus] = useState("waiting");
    const [remotePlaybackBlocked, setRemotePlaybackBlocked] = useState(false);

    const localVideoRef = useRef(null);
    const remoteVideoRef = useRef(null);

    /*
     * ============================
     * LOAD MEETINGS
     * ============================
     */

    useEffect(() => {
        let cancelled = false;

        const loadMeetings = async () => {
            setMeetingsLoadStatus("loading");

            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/meetings`
                );

                if (!Array.isArray(data)) {
                    throw new Error("Invalid meetings response.");
                }

                if (!cancelled) {
                    setMeetings(data);
                    setMeetingsLoadStatus("loaded");
                }
            } catch (error) {
                if (!cancelled) {
                    setMeetingsLoadStatus("error");
                    setError(error.message);
                }
            }
        };

        loadMeetings();

        return () => {
            cancelled = true;
        };
    }, [projectId]);

    const handleSelectMeeting = (meetingId) => {
        updateParams({ meetingId });
    };

    const handleClearMeetingSelection = () => {
        updateParams({ meetingId: null });
    };

    const handleJoinMeeting = (meeting) => {
        if (inMeeting || meeting.status !== "LIVE" ||
            !meetings.some((item) => item.id === meeting.id)) {
            return;
        }

        setError("");
        handleSelectMeeting(meeting.id);

        // Only an explicit click on Join Meeting can start the WebRTC session.
        setActiveMeetingId(meeting.id);
        setInMeeting(true);
    };

    /*
     * One WebRTC session owns the local media, STOMP subscription and peer
     * connection. READY is sent only after a peer with local tracks exists.
     */
    useEffect(() => {
        if (!inMeeting || !activeMeetingId) {
            return;
        }

        let disposed = false;
        let stream = null;
        let client = null;
        let connection = null;

        const destination =
            `/app/projects/${projectId}/meeting/${activeMeetingId}/signal`;
        const topic =
            `/topic/projects/${projectId}/meeting/${activeMeetingId}/signal`;

        const createReadyToken = () =>
            typeof crypto !== "undefined" &&
            typeof crypto.randomUUID === "function"
                ? crypto.randomUUID()
                : `${Date.now()}-${Math.random()}`;

        const isCurrent = (session) =>
            !disposed && connection === session &&
            client !== null && client.connected;

        const publish = (session, type, data) => {
            if (!isCurrent(session)) {
                return false;
            }

            try {
                client.publish({
                    destination,
                    body: JSON.stringify({ type, data })
                });
                return true;
            } catch (error) {
                console.error("WebRTC signal send failed:", type, error);
                return false;
            }
        };

        const sendReady = (session) => {
            if (!session.peer || session.peer.signalingState === "closed") {
                return false;
            }

            if (publish(session, "READY", session.token)) {
                console.log("WebRTC READY sent");
                return true;
            }

            return false;
        };

        // Preserve the existing SDP/ICE JSON fields and include session tokens
        // to reject delayed messages from previous connections after refresh.
        const sendPeerSignal = (session, type, payload) =>
            publish(session, type, JSON.stringify({
                ...payload,
                senderReadyToken: session.token,
                recipientReadyToken: session.remoteToken
            }));

        const clearRemoteVideo = () => {
            if (remoteVideoRef.current) {
                remoteVideoRef.current.srcObject = null;
            }
        };

        const closePeer = (session) => {
            const peer = session.peer;
            session.peer = null;
            session.pendingIce = [];
            session.offerSent = false;

            if (peer) {
                peer.ontrack = null;
                peer.onicecandidate = null;
                peer.onconnectionstatechange = null;
                peer.oniceconnectionstatechange = null;
                peer.close();
            }

            clearRemoteVideo();
            if (!disposed) {
                setRemotePlaybackBlocked(false);
            }
        };

        const closeConnection = () => {
            const session = connection;
            connection = null;

            if (!session) {
                return;
            }

            if (session.readyTimer !== null) {
                clearInterval(session.readyTimer);
            }

            closePeer(session);
            session.pendingSignals = [];
        };

        const setupPeer = (session) => {
            closePeer(session);
            const peer = new RTCPeerConnection(ICE_SERVERS);
            session.peer = peer;

            stream.getTracks().forEach((track) => {
                peer.addTrack(track, stream);
            });

            // Some browsers deliver individual tracks without event.streams.
            const fallbackStream = new MediaStream();

            peer.ontrack = (event) => {
                if (!isCurrent(session) || session.peer !== peer) {
                    return;
                }

                const remoteStream = event.streams[0] || fallbackStream;
                if (!event.streams[0] &&
                    !fallbackStream.getTracks().includes(event.track)) {
                    fallbackStream.addTrack(event.track);
                }

                const video = remoteVideoRef.current;
                if (video) {
                    if (video.srcObject !== remoteStream) {
                        video.srcObject = remoteStream;
                    }
                    video.play().then(() => {
                        if (isCurrent(session) && session.peer === peer) {
                            setRemotePlaybackBlocked(false);
                        }
                    }).catch((error) => {
                        if (isCurrent(session) && session.peer === peer &&
                            error.name !== "AbortError") {
                            setRemotePlaybackBlocked(true);
                            console.warn("Remote autoplay blocked:", error);
                        }
                    });
                }

                console.log("Remote media track received:", event.track.kind);
            };

            peer.onicecandidate = (event) => {
                if (!event.candidate || !isCurrent(session) ||
                    session.peer !== peer || !session.remoteToken) {
                    return;
                }

                if (sendPeerSignal(
                    session,
                    "ICE_CANDIDATE",
                    event.candidate.toJSON()
                )) {
                    console.log("WebRTC ICE candidate sent");
                }
            };

            peer.onconnectionstatechange = () => {
                if (!isCurrent(session) || session.peer !== peer) {
                    return;
                }

                const state = peer.connectionState;
                console.log("WebRTC connection state:", state);

                if (state === "connected") {
                    setPeerStatus("connected");
                } else if (state === "failed") {
                    setPeerStatus("failed");
                } else if (state === "disconnected") {
                    setPeerStatus("disconnected");
                } else if (state === "connecting") {
                    setPeerStatus("connecting");
                }
            };

            peer.oniceconnectionstatechange = () => {
                if (isCurrent(session) && session.peer === peer) {
                    console.log("WebRTC ICE state:", peer.iceConnectionState);
                }
            };

            console.log("WebRTC peer connection created; local tracks added");
            return peer;
        };

        const flushIce = async (session, peer) => {
            while (session.pendingIce.length > 0 &&
            isCurrent(session) && session.peer === peer) {
                const candidate = session.pendingIce.shift();
                try {
                    await peer.addIceCandidate(candidate);
                } catch (error) {
                    console.warn("Unable to apply queued ICE candidate:", error);
                }
            }
        };

        const maybeCreateOffer = async (session) => {
            if (!isCurrent(session) || !session.peer ||
                session.offerSent ||
                session.localId === null || session.remoteId === null ||
                session.localId >= session.remoteId) {
                return;
            }

            const peer = session.peer;
            try {
                // If publishing failed after setting the description, retry
                // sending that description instead of generating another offer.
                if (peer.signalingState === "stable") {
                    const offer = await peer.createOffer();
                    if (!isCurrent(session) || session.peer !== peer) {
                        return;
                    }
                    await peer.setLocalDescription(offer);
                }

                if (!isCurrent(session) || session.peer !== peer ||
                    peer.signalingState !== "have-local-offer") {
                    return;
                }

                if (sendPeerSignal(session, "OFFER", {
                    type: peer.localDescription.type,
                    sdp: peer.localDescription.sdp
                })) {
                    session.offerSent = true;
                    setPeerStatus("connecting");
                    console.log("WebRTC OFFER sent by deterministic caller");
                }
            } catch (error) {
                if (isCurrent(session) && session.peer === peer) {
                    console.error("Error creating WebRTC OFFER:", error);
                }
            }
        };

        const processPeerSignal = async (session, signal) => {
            const peer = session.peer;
            if (!isCurrent(session) || !peer ||
                session.localId === null || session.remoteId === null ||
                signal.senderId !== session.remoteId) {
                return;
            }

            const { senderReadyToken, recipientReadyToken, ...payload } =
                signal.payload;

            if ((senderReadyToken && senderReadyToken !== session.remoteToken) ||
                (recipientReadyToken && recipientReadyToken !== session.token)) {
                return;
            }

            if (signal.type === "ICE_CANDIDATE") {
                if (!peer.remoteDescription) {
                    if (session.pendingIce.length < 256) {
                        session.pendingIce.push(payload);
                    }
                    console.log("Remote ICE candidate queued");
                } else {
                    try {
                        await peer.addIceCandidate(payload);
                    } catch (error) {
                        console.warn("Unable to add remote ICE candidate:", error);
                    }
                }
                return;
            }

            if (signal.type === "OFFER") {
                if (session.remoteId >= session.localId ||
                    payload.type !== "offer" ||
                    peer.signalingState !== "stable" || peer.remoteDescription) {
                    return;
                }

                await peer.setRemoteDescription(payload);
                if (!isCurrent(session) || session.peer !== peer) {
                    return;
                }

                await flushIce(session, peer);
                if (!isCurrent(session) || session.peer !== peer) {
                    return;
                }

                const answer = await peer.createAnswer();
                if (!isCurrent(session) || session.peer !== peer) {
                    return;
                }

                await peer.setLocalDescription(answer);
                if (!isCurrent(session) || session.peer !== peer) {
                    return;
                }

                if (sendPeerSignal(session, "ANSWER", {
                    type: peer.localDescription.type,
                    sdp: peer.localDescription.sdp
                })) {
                    setPeerStatus("connecting");
                    console.log("WebRTC ANSWER sent");
                }
                return;
            }

            if (signal.type === "ANSWER" &&
                session.localId < session.remoteId &&
                payload.type === "answer" &&
                peer.signalingState === "have-local-offer") {
                await peer.setRemoteDescription(payload);
                if (!isCurrent(session) || session.peer !== peer) {
                    return;
                }

                await flushIce(session, peer);
                console.log("Remote ANSWER set successfully");
            }
        };

        const drainPendingSignals = async (session) => {
            if (session.localId === null || session.remoteId === null) {
                return;
            }

            const queued = session.pendingSignals;
            session.pendingSignals = [];

            for (const signal of queued) {
                if (!isCurrent(session)) {
                    return;
                }
                if (signal.senderId !== session.remoteId) {
                    continue;
                }

                const token = signal.payload.senderReadyToken;
                if (token && token !== session.remoteToken) {
                    // The new partner READY might arrive after its ICE/OFFER.
                    if (!session.retiredTokens.has(token)) {
                        session.pendingSignals.push(signal);
                    }
                    continue;
                }

                try {
                    await processPeerSignal(session, signal);
                } catch (error) {
                    console.error("WebRTC queued signal failed:", signal.type, error);
                }
            }
        };

        const receiveSignal = async (session, rawMessage) => {
            if (!isCurrent(session)) {
                return;
            }

            const signal = JSON.parse(rawMessage.body);
            const senderId = Number(signal.senderId);

            if (!Number.isSafeInteger(senderId) || senderId <= 0 ||
                typeof signal.data !== "string") {
                return;
            }

            if (signal.type === "READY") {
                const token = signal.data;
                if (!token) {
                    return;
                }

                if (token === session.token) {
                    session.localId = senderId;
                    console.log("Local WebRTC user ID:", senderId);

                    // A second tab of the same user cannot be a distinct peer.
                    if (session.remoteId === senderId) {
                        session.remoteId = null;
                        session.remoteToken = null;
                        session.pendingSignals = [];
                    }
                } else {
                    if (senderId === session.localId ||
                        session.retiredTokens.has(token)) {
                        return;
                    }

                    // This meeting view supports one remote participant.
                    if (session.remoteId !== null &&
                        session.remoteId !== senderId) {
                        return;
                    }

                    if (session.remoteToken !== token) {
                        if (session.remoteToken !== null) {
                            session.retiredTokens.add(session.remoteToken);
                            setupPeer(session);
                            setPeerStatus("waiting");
                            console.log("Remote participant rejoined; peer recreated");
                        }

                        session.remoteId = senderId;
                        session.remoteToken = token;
                        console.log("Remote WebRTC user ID:", senderId);
                        // Reply once to the new participant after our PC is ready.
                        // Periodic READY retries cover missed initial broadcasts.
                        sendReady(session);
                    }
                }

                await drainPendingSignals(session);
                await maybeCreateOffer(session);
                return;
            }

            if (!["OFFER", "ANSWER", "ICE_CANDIDATE"].includes(signal.type) ||
                senderId === session.localId) {
                return;
            }

            const payload = JSON.parse(signal.data);
            if (!payload || typeof payload !== "object" ||
                Array.isArray(payload)) {
                return;
            }

            if (payload.senderReadyToken === session.token ||
                (payload.recipientReadyToken &&
                    payload.recipientReadyToken !== session.token) ||
                session.retiredTokens.has(payload.senderReadyToken) ||
                (session.remoteId !== null && senderId !== session.remoteId)) {
                return;
            }

            const incoming = { type: signal.type, senderId, payload };

            // Do not discard early OFFER/ICE while READY echoes are in flight.
            if (session.localId === null || session.remoteId === null ||
                (payload.senderReadyToken &&
                    payload.senderReadyToken !== session.remoteToken)) {
                if (session.pendingSignals.length < 256) {
                    session.pendingSignals.push(incoming);
                }
                return;
            }

            await processPeerSignal(session, incoming);
        };

        // STOMP callbacks are asynchronous. Serialization prevents overlapping
        // setRemoteDescription/createAnswer/addIceCandidate operations.
        const enqueue = (session, work) => {
            session.queue = session.queue.then(async () => {
                if (isCurrent(session)) {
                    await work();
                }
            }).catch((error) => {
                if (isCurrent(session)) {
                    console.error("Error processing WebRTC signal:", error);
                }
            });
        };

        const start = async () => {
            try {
                setWebRTCSocketConnected(false);
                setPeerStatus("connecting");
                setRemotePlaybackBlocked(false);

                const token = localStorage.getItem("token");
                if (!token) {
                    throw new Error("Please log in again before joining a meeting.");
                }

                if (!navigator.mediaDevices?.getUserMedia) {
                    throw new Error("Camera and microphone require localhost or HTTPS.");
                }

                const acquiredStream = await navigator.mediaDevices.getUserMedia({
                    video: true,
                    audio: true
                });

                if (disposed) {
                    acquiredStream.getTracks().forEach((track) => track.stop());
                    return;
                }

                stream = acquiredStream;

                if (localVideoRef.current) {
                    localVideoRef.current.srcObject = stream;
                }
                console.log("Local camera and microphone started");

                client = createWebRTCSocket(token);

                client.onConnect = () => {
                    if (disposed) {
                        return;
                    }

                    closeConnection();

                    const session = {
                        token: createReadyToken(),
                        localId: null,
                        remoteId: null,
                        remoteToken: null,
                        retiredTokens: new Set(),
                        peer: null,
                        pendingSignals: [],
                        pendingIce: [],
                        offerSent: false,
                        queue: Promise.resolve(),
                        readyTimer: null
                    };
                    connection = session;

                    try {
                        // Prepare media and handlers BEFORE announcing READY.
                        setupPeer(session);
                        client.subscribe(topic, (message) => {
                            enqueue(session, () => receiveSignal(session, message));
                        });
                        setWebRTCSocketConnected(true);
                        setPeerStatus("waiting");
                        console.log("Subscribed to WebRTC meeting:", activeMeetingId);

                        sendReady(session);

                        // A single retry loop handles late subscription
                        // registration or missed READY. Stop sending on success.
                        session.readyTimer = setInterval(() => {
                            if (!isCurrent(session) ||
                                session.peer?.connectionState === "connected") {
                                return;
                            }

                            enqueue(session, async () => {
                                sendReady(session);
                                await maybeCreateOffer(session);
                            });
                        }, 1500);
                    } catch (error) {
                        closeConnection();
                        setWebRTCSocketConnected(false);
                        setPeerStatus("failed");
                        console.error("WebRTC setup failed:", error);
                    }
                };

                client.onWebSocketClose = () => {
                    if (disposed) {
                        return;
                    }

                    closeConnection();
                    setWebRTCSocketConnected(false);
                    setPeerStatus("disconnected");
                    console.log("WebRTC WebSocket disconnected");
                };

                client.onStompError = (frame) => {
                    if (!disposed) {
                        console.error("WebRTC STOMP error:", frame.headers["message"]);
                    }
                };

                client.onWebSocketError = (error) => {
                    if (!disposed) {
                        console.error("WebRTC WebSocket error:", error);
                    }
                };

                client.activate();
            } catch (error) {
                if (!disposed) {
                    console.error("Meeting startup failed:", error);
                    setError(
                        error.name === "NotAllowedError" ||
                        error.name === "NotFoundError" ||
                        error.name === "NotReadableError"
                            ? "Unable to access camera or microphone. Check permissions and device availability."
                            : error.message || "Unable to start the video meeting."
                    );
                    setInMeeting(false);
                    setActiveMeetingId(null);
                }
            }
        };

        start();

        return () => {
            disposed = true;
            closeConnection();

            if (client) {
                // STOMP deactivation also removes its active subscription.
                Promise.resolve(client.deactivate()).catch((error) => {
                    console.warn("WebRTC socket cleanup failed:", error);
                });
            }

            if (stream) {
                stream.getTracks().forEach((track) => track.stop());
            }

            if (localVideoRef.current) {
                localVideoRef.current.srcObject = null;
            }
            clearRemoteVideo();
        };
    }, [inMeeting, activeMeetingId, projectId]);

    /*
     * ============================
     * START MEETING
     * ============================
     */

    const handleStartMeeting = async (
        meetingId
    ) => {
        try {
            await apiRequest(
                `/api/projects/${projectId}/meetings/${meetingId}/start`,
                {
                    method: "POST"
                }
            );

            const data =
                await apiRequest(
                    `/api/projects/${projectId}/meetings`
                );

            if (!Array.isArray(data)) {
                throw new Error("Invalid meetings response.");
            }
            setMeetings(data);
            setMeetingsLoadStatus("loaded");
        } catch (error) {
            setError(error.message);
        }
    };

    /*
     * ============================
     * CREATE MEETING
     * ============================
     */

    const handleCreateMeeting = async (
        event
    ) => {
        event.preventDefault();

        try {
            await apiRequest(
                `/api/projects/${projectId}/meetings`,
                {
                    method: "POST",

                    body: JSON.stringify({
                        title,
                        description,
                        scheduledAt
                    })
                }
            );

            setTitle("");
            setDescription("");
            setScheduledAt("");

            const data =
                await apiRequest(
                    `/api/projects/${projectId}/meetings`
                );

            if (!Array.isArray(data)) {
                throw new Error("Invalid meetings response.");
            }
            setMeetings(data);
            setMeetingsLoadStatus("loaded");
        } catch (error) {
            setError(error.message);
        }
    };

    /*
     * ============================
     * END MEETING
     * ============================
     */

    const handleEndMeeting = async (
        meetingId
    ) => {
        try {
            await apiRequest(
                `/api/projects/${projectId}/meetings/${meetingId}/end`,
                {
                    method: "POST"
                }
            );

            if (activeMeetingId === meetingId && inMeeting) {
                handleLeaveMeeting();
            }

            const data =
                await apiRequest(
                    `/api/projects/${projectId}/meetings`
                );

            if (!Array.isArray(data)) {
                throw new Error("Invalid meetings response.");
            }
            setMeetings(data);
            setMeetingsLoadStatus("loaded");
        } catch (error) {
            setError(error.message);
        }
    };

    /*
     * ============================
     * CANCEL MEETING
     * ============================
     */

    const handleCancelMeeting = async (
        meetingId
    ) => {
        try {
            await apiRequest(
                `/api/projects/${projectId}/meetings/${meetingId}/cancel`,
                {
                    method: "POST"
                }
            );

            const data =
                await apiRequest(
                    `/api/projects/${projectId}/meetings`
                );

            if (!Array.isArray(data)) {
                throw new Error("Invalid meetings response.");
            }
            setMeetings(data);
            setMeetingsLoadStatus("loaded");
        } catch (error) {
            setError(error.message);
        }
    };

    /*
     * ============================
     * LEAVE MEETING
     * ============================
     */

    const handleLeaveMeeting = () => {
        // Leaving the call must not erase the URL-selected meeting.
        setInMeeting(false);
        setActiveMeetingId(null);
        setWebRTCSocketConnected(false);
        setPeerStatus("waiting");
        setRemotePlaybackBlocked(false);
        console.log("Left WebRTC meeting");
    };

    const handlePlayRemoteVideo = async () => {
        const video = remoteVideoRef.current;
        if (!video) {
            return;
        }

        try {
            await video.play();
            setRemotePlaybackBlocked(false);
        } catch (error) {
            console.warn("Unable to play remote video:", error);
            setRemotePlaybackBlocked(true);
        }
    };

    /*
     * ============================
     * ERROR DISPLAY
     * ============================
     */

    if (error && !inMeeting) {
        return (
            <div
                style={{
                    maxWidth: "900px",
                    margin: "0 auto"
                }}
            >
                <div
                    style={{
                        padding: "20px",
                        border: "1px solid #ccc",
                        borderRadius: "8px",
                        backgroundColor: "#fafafa"
                    }}
                >
                    <h2 style={{ marginTop: "0" }}>
                        Meeting Error
                    </h2>

                    <p style={{ marginBottom: "16px" }}>
                        {error}
                    </p>

                    <button
                        onClick={() => setError("")}
                        style={{
                            padding: "8px 14px",
                            cursor: "pointer"
                        }}
                    >
                        Close
                    </button>
                </div>
            </div>
        );
    }

    return (
        <div
            style={{
                maxWidth: "1100px",
                margin: "0 auto"
            }}
        >
            <div
                style={{
                    marginBottom: "24px"
                }}
            >
                <h2
                    style={{
                        marginBottom: "8px"
                    }}
                >
                    Project Meetings
                </h2>

                <p
                    style={{
                        margin: "0"
                    }}
                >
                    Create, manage, and join project video meetings.
                </p>
            </div>

            {error && inMeeting && (
                <p role="alert" style={{ color: "#b91c1c" }}>
                    {error}{" "}
                    <button onClick={() => setError("")}>Dismiss</button>
                </p>
            )}

            {/* Create Meeting */}
            <div
                style={{
                    padding: "20px",
                    marginBottom: "24px",
                    border: "1px solid #ccc",
                    borderRadius: "8px",
                    backgroundColor: "#fafafa"
                }}
            >
                <h3
                    style={{
                        marginTop: "0",
                        marginBottom: "18px"
                    }}
                >
                    Create Meeting
                </h3>

                <form onSubmit={handleCreateMeeting}>
                    <div
                        style={{
                            marginBottom: "14px"
                        }}
                    >
                        <label>
                            <strong>Title</strong>
                        </label>

                        <br />

                        <input
                            type="text"
                            value={title}
                            onChange={(event) =>
                                setTitle(event.target.value)
                            }
                            required
                            style={{
                                width: "100%",
                                boxSizing: "border-box",
                                padding: "10px",
                                marginTop: "6px"
                            }}
                        />
                    </div>

                    <div
                        style={{
                            marginBottom: "14px"
                        }}
                    >
                        <label>
                            <strong>Description</strong>
                        </label>

                        <br />

                        <textarea
                            value={description}
                            onChange={(event) =>
                                setDescription(event.target.value)
                            }
                            rows="4"
                            style={{
                                width: "100%",
                                boxSizing: "border-box",
                                padding: "10px",
                                marginTop: "6px",
                                resize: "vertical"
                            }}
                        />
                    </div>

                    <div
                        style={{
                            marginBottom: "18px"
                        }}
                    >
                        <label>
                            <strong>Scheduled At</strong>
                        </label>

                        <br />

                        <input
                            type="datetime-local"
                            value={scheduledAt}
                            onChange={(event) =>
                                setScheduledAt(event.target.value)
                            }
                            required
                            style={{
                                padding: "10px",
                                marginTop: "6px"
                            }}
                        />
                    </div>

                    <button
                        type="submit"
                        style={{
                            padding: "9px 16px",
                            cursor: "pointer"
                        }}
                    >
                        Create Meeting
                    </button>
                </form>
            </div>

            {/* Meetings List */}
            <div>
                <h3
                    style={{
                        marginBottom: "16px"
                    }}
                >
                    Meetings
                </h3>

                {invalidMeetingId && (
                    <p role="alert" style={{ color: "#b45309" }}>
                        Invalid meeting ID in the URL. Select an available meeting.
                    </p>
                )}

                {unavailableMeeting && (
                    <p role="alert" style={{ color: "#b45309" }}>
                        The selected meeting is unavailable in this project.
                        Select another meeting to continue.
                    </p>
                )}

                {hasMeetingParam && (
                    <button
                        type="button"
                        onClick={handleClearMeetingSelection}
                        style={{
                            padding: "7px 12px",
                            marginBottom: "12px",
                            cursor: "pointer"
                        }}
                    >
                        Clear Meeting Selection
                    </button>
                )}

                {meetingsLoadStatus === "loading" ? (
                    <p role="status">Loading meetings...</p>
                ) : meetingsLoadStatus === "error" ? (
                    <p role="alert">Meetings could not be loaded. Refresh to try again.</p>
                ) : meetings.length === 0 ? (
                    <div
                        style={{
                            padding: "20px",
                            border: "1px solid #ccc",
                            borderRadius: "8px",
                            backgroundColor: "#fafafa"
                        }}
                    >
                        <p style={{ margin: "0" }}>
                            No meetings found.
                        </p>
                    </div>
                ) : (
                    meetings.map((meeting) => (
                        <div
                            key={meeting.id}
                            style={{
                                padding: "20px",
                                marginBottom: "16px",
                                border: selectedMeeting?.id === meeting.id
                                    ? "2px solid #2563eb"
                                    : "1px solid #ccc",
                                borderRadius: "8px",
                                backgroundColor: "#fff"
                            }}
                        >
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    alignItems: "flex-start",
                                    gap: "16px",
                                    marginBottom: "12px"
                                }}
                            >
                                <div>
                                    <h3
                                        style={{
                                            margin: "0 0 8px 0"
                                        }}
                                    >
                                        {meeting.title}
                                    </h3>

                                    {selectedMeeting?.id === meeting.id && (
                                        <p style={{
                                            margin: "0 0 8px",
                                            color: "#1d4ed8",
                                            fontSize: "13px",
                                            fontWeight: "bold"
                                        }}>
                                            Selected Meeting
                                        </p>
                                    )}

                                    <p
                                        style={{
                                            margin: "0",
                                            color: "#555"
                                        }}
                                    >
                                        {meeting.description ||
                                            "No description provided."}
                                    </p>
                                </div>

                                <span
                                    style={{
                                        padding: "5px 10px",
                                        border: "1px solid #ccc",
                                        borderRadius: "6px",
                                        fontSize: "13px",
                                        fontWeight: "bold",
                                        whiteSpace: "nowrap"
                                    }}
                                >
                                {meeting.status}
                            </span>
                            </div>

                            <div
                                style={{
                                    marginBottom: "16px",
                                    fontSize: "14px"
                                }}
                            >
                                <p
                                    style={{
                                        margin: "6px 0"
                                    }}
                                >
                                    <strong>Scheduled At:</strong>{" "}
                                    {meeting.scheduledAt}
                                </p>

                                <p
                                    style={{
                                        margin: "6px 0"
                                    }}
                                >
                                    <strong>Created At:</strong>{" "}
                                    {meeting.createdAt}
                                </p>
                            </div>

                            {/* Meeting Actions */}
                            <div
                                style={{
                                    display: "flex",
                                    flexWrap: "wrap",
                                    gap: "8px"
                                }}
                            >
                                <button
                                    type="button"
                                    onClick={() => handleSelectMeeting(meeting.id)}
                                    disabled={selectedMeeting?.id === meeting.id}
                                    aria-pressed={selectedMeeting?.id === meeting.id}
                                    style={{
                                        padding: "8px 14px",
                                        cursor: selectedMeeting?.id === meeting.id
                                            ? "default"
                                            : "pointer"
                                    }}
                                >
                                    {selectedMeeting?.id === meeting.id
                                        ? "Selected"
                                        : "Select Meeting"}
                                </button>

                                {meeting.status === "SCHEDULED" && (
                                    <button
                                        onClick={() =>
                                            handleStartMeeting(
                                                meeting.id
                                            )
                                        }
                                        style={{
                                            padding: "8px 14px",
                                            cursor: "pointer"
                                        }}
                                    >
                                        Start Meeting
                                    </button>
                                )}

                                {meeting.status === "LIVE" && (
                                    <button
                                        onClick={() =>
                                            handleEndMeeting(
                                                meeting.id
                                            )
                                        }
                                        style={{
                                            padding: "8px 14px",
                                            cursor: "pointer"
                                        }}
                                    >
                                        End Meeting
                                    </button>
                                )}

                                {meeting.status === "SCHEDULED" && (
                                    <button
                                        onClick={() =>
                                            handleCancelMeeting(
                                                meeting.id
                                            )
                                        }
                                        style={{
                                            padding: "8px 14px",
                                            cursor: "pointer"
                                        }}
                                    >
                                        Cancel Meeting
                                    </button>
                                )}

                                {meeting.status === "LIVE" && (
                                    <button
                                        disabled={inMeeting}
                                        onClick={() => handleJoinMeeting(meeting)}
                                        style={{
                                            padding: "8px 14px",
                                            cursor: "pointer"
                                        }}
                                    >
                                        Join Meeting
                                    </button>
                                )}
                            </div>

                            {/* Video Meeting */}
                            {inMeeting &&
                                activeMeetingId ===
                                meeting.id && (
                                    <div
                                        style={{
                                            marginTop: "20px",
                                            padding: "18px",
                                            borderTop:
                                                "1px solid #ccc",
                                            backgroundColor: "#fafafa",
                                            borderRadius: "8px"
                                        }}
                                    >
                                        <div
                                            style={{
                                                display: "flex",
                                                justifyContent:
                                                    "space-between",
                                                alignItems:
                                                    "center",
                                                marginBottom:
                                                    "16px"
                                            }}
                                        >
                                            <div>
                                                <h3
                                                    style={{
                                                        margin: "0 0 6px 0"
                                                    }}
                                                >
                                                    Video Meeting
                                                </h3>

                                                <p
                                                    style={{
                                                        margin: "0",
                                                        fontSize:
                                                            "14px"
                                                    }}
                                                >
                                                    Meeting ID:{" "}
                                                    {
                                                        activeMeetingId
                                                    }
                                                </p>
                                            </div>

                                            <span
                                                style={{
                                                    fontSize:
                                                        "13px"
                                                }}
                                            >
                                            {!webRTCSocketConnected
                                                ? (peerStatus === "disconnected"
                                                    ? "○ Signaling disconnected"
                                                    : peerStatus === "failed"
                                                        ? "○ Connection setup failed"
                                                        : "○ Connecting...")
                                                : peerStatus === "connected"
                                                    ? "● Connected"
                                                    : peerStatus === "failed"
                                                        ? "○ Video connection failed"
                                                        : peerStatus === "disconnected"
                                                            ? "○ Video disconnected"
                                                            : peerStatus === "waiting"
                                                                ? "○ Waiting for participant"
                                                                : "○ Connecting video..."}
                                        </span>
                                        </div>

                                        <div
                                            style={{
                                                display: "grid",
                                                gridTemplateColumns:
                                                    "repeat(auto-fit, minmax(280px, 1fr))",
                                                gap: "16px",
                                                marginBottom: "18px"
                                            }}
                                        >
                                            <div>
                                                <p
                                                    style={{
                                                        marginTop:
                                                            "0",
                                                        marginBottom:
                                                            "8px",
                                                        fontWeight:
                                                            "bold"
                                                    }}
                                                >
                                                    Your Video
                                                </p>

                                                <video
                                                    ref={
                                                        localVideoRef
                                                    }
                                                    autoPlay
                                                    muted
                                                    playsInline
                                                    style={{
                                                        width: "100%",
                                                        maxWidth:
                                                            "500px",
                                                        aspectRatio:
                                                            "16 / 9",
                                                        objectFit:
                                                            "cover",
                                                        backgroundColor:
                                                            "#000",
                                                        borderRadius:
                                                            "8px",
                                                        border:
                                                            "1px solid #ccc"
                                                    }}
                                                />
                                            </div>

                                            <div>
                                                <p
                                                    style={{
                                                        marginTop:
                                                            "0",
                                                        marginBottom:
                                                            "8px",
                                                        fontWeight:
                                                            "bold"
                                                    }}
                                                >
                                                    Remote Video
                                                </p>

                                                <video
                                                    id="remoteVideo"
                                                    ref={remoteVideoRef}
                                                    autoPlay
                                                    playsInline
                                                    style={{
                                                        width: "100%",
                                                        maxWidth:
                                                            "500px",
                                                        aspectRatio:
                                                            "16 / 9",
                                                        objectFit:
                                                            "cover",
                                                        backgroundColor:
                                                            "#000",
                                                        borderRadius:
                                                            "8px",
                                                        border:
                                                            "1px solid #ccc"
                                                    }}
                                                />
                                                {remotePlaybackBlocked && (
                                                    <button
                                                        onClick={handlePlayRemoteVideo}
                                                        style={{
                                                            marginTop: "8px",
                                                            padding: "8px 14px",
                                                            cursor: "pointer"
                                                        }}
                                                    >
                                                        Play remote video and audio
                                                    </button>
                                                )}
                                            </div>
                                        </div>

                                        <button
                                            onClick={
                                                handleLeaveMeeting
                                            }
                                            style={{
                                                padding:
                                                    "9px 16px",
                                                cursor:
                                                    "pointer"
                                            }}
                                        >
                                            Leave Meeting
                                        </button>
                                    </div>
                                )}
                        </div>
                    ))
                )}
            </div>
        </div>
    );
}

export default Meetings;
