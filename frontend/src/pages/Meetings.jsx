import { apiRequest } from "../api/api";
import { useEffect, useRef, useState } from "react";
import { createWebRTCSocket } from "../api/webrtcSocket";

const ICE_SERVERS = {
    iceServers: [
        {
            urls: "stun:stun.l.google.com:19302"
        }
    ]
};

function Meetings({ projectId }) {
    const [meetings, setMeetings] = useState([]);
    const [error, setError] = useState("");

    const [title, setTitle] = useState("");
    const [description, setDescription] = useState("");
    const [scheduledAt, setScheduledAt] = useState("");

    const [selectedMeetingId, setSelectedMeetingId] =
        useState(null);

    const [inMeeting, setInMeeting] =
        useState(false);

    const [localStream, setLocalStream] =
        useState(null);

    const [webRTCSocketConnected, setWebRTCSocketConnected] =
        useState(false);

    const localVideoRef = useRef(null);
    const webRTCSocketRef = useRef(null);
    const peerConnectionRef = useRef(null);

    /*
     * ============================
     * WebRTC READY HANDSHAKE STATE
     * ============================
     */

    // Unique value used to recognize our own READY message.
    const readyTokenRef = useRef(null);

    // Our numeric user ID returned by the backend.
    const localUserIdRef = useRef(null);

    // Other participant's numeric user ID.
    const remoteUserIdRef = useRef(null);

    // Prevent creating more than one OFFER.
    const offerCreatedRef = useRef(false);

    // Prevent duplicate READY messages.
    const readySentRef = useRef(false);

    /*
     * ICE candidates that we sent.
     *
     * The backend broadcasts our own message back to us,
     * so this allows us to ignore our own echoed ICE.
     */
    const sentIceCandidatesRef = useRef(
        new Set()
    );

    /*
     * ICE candidates can arrive before the remote
     * description is available.
     */
    const pendingIceCandidatesRef = useRef([]);

    /*
     * Used when READY arrives before the peer connection
     * has been created.
     */
    const maybeCreateOfferRef = useRef(null);

    /*
     * ============================
     * LOAD MEETINGS
     * ============================
     */

    useEffect(() => {
        const loadMeetings = async () => {
            try {
                const data =
                    await apiRequest(
                        `/api/projects/${projectId}/meetings`
                    );

                setMeetings(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadMeetings();
    }, [projectId]);

    /*
     * ============================
     * START LOCAL MEDIA
     * ============================
     */

    useEffect(() => {
        if (!inMeeting) {
            return;
        }

        const startLocalMedia = async () => {
            try {
                const stream =
                    await navigator.mediaDevices.getUserMedia(
                        {
                            video: true,
                            audio: true
                        }
                    );

                setLocalStream(stream);

                if (localVideoRef.current) {
                    localVideoRef.current.srcObject =
                        stream;
                }

                console.log(
                    "Local camera and microphone started"
                );
            } catch (error) {
                console.error(
                    "Camera/microphone error:",
                    error
                );

                setError(
                    "Unable to access camera or microphone."
                );
            }
        };

        startLocalMedia();

        return () => {
            /*
             * Do not stop the stream here.
             *
             * handleLeaveMeeting() handles the final
             * cleanup when the user leaves.
             */
        };
    }, [inMeeting]);

    /*
     * ============================
     * WEBRTC STOMP CONNECTION
     * ============================
     */

    useEffect(() => {
        if (
            !inMeeting ||
            !selectedMeetingId
        ) {
            return;
        }

        const token =
            localStorage.getItem("token");

        if (!token) {
            console.error(
                "JWT token not found"
            );
            return;
        }

        /*
         * Reset handshake state for this meeting.
         */
        readyTokenRef.current =
            typeof crypto !== "undefined" &&
            crypto.randomUUID
                ? crypto.randomUUID()
                : `${Date.now()}-${Math.random()}`;

        localUserIdRef.current = null;
        remoteUserIdRef.current = null;
        offerCreatedRef.current = false;
        readySentRef.current = false;

        const client =
            createWebRTCSocket(token);

        client.onConnect = () => {
            console.log(
                "WebRTC WebSocket connected"
            );

            setWebRTCSocketConnected(true);

            /*
             * IMPORTANT:
             *
             * Subscribe FIRST.
             *
             * Only after the subscription is active
             * do we send READY.
             */
            client.subscribe(
                `/topic/projects/${projectId}/meeting/${selectedMeetingId}/signal`,
                async (message) => {
                    try {
                        const signal =
                            JSON.parse(
                                message.body
                            );

                        console.log(
                            "WebRTC signal received:",
                            signal
                        );

                        /*
                         * ============================
                         * READY
                         * ============================
                         */

                        if (
                            signal.type ===
                            "READY"
                        ) {
                            /*
                             * Our READY message is
                             * identified by its unique token.
                             */
                            if (
                                signal.data ===
                                readyTokenRef.current
                            ) {
                                localUserIdRef.current =
                                    signal.senderId;

                                console.log(
                                    "Local WebRTC user ID:",
                                    signal.senderId
                                );
                            } else {
                                /*
                                 * This READY came from
                                 * another participant.
                                 */
                                remoteUserIdRef.current =
                                    signal.senderId;

                                console.log(
                                    "Remote WebRTC user ID:",
                                    signal.senderId
                                );
                            }

                            /*
                             * Now that the local and remote
                             * IDs may be known, check whether
                             * this participant should create
                             * the OFFER.
                             */
                            if (
                                maybeCreateOfferRef.current
                            ) {
                                maybeCreateOfferRef.current();
                            }

                            return;
                        }

                        /*
                         * ============================
                         * ICE CANDIDATE
                         * ============================
                         */

                        if (
                            signal.type ===
                            "ICE_CANDIDATE"
                        ) {
                            const candidateData =
                                signal.data;

                            /*
                             * Ignore our own ICE using
                             * sender ID when available.
                             */
                            if (
                                localUserIdRef.current !== null &&
                                signal.senderId ===
                                localUserIdRef.current
                            ) {
                                console.log(
                                    "Ignoring own ICE candidate"
                                );

                                return;
                            }

                            /*
                             * Additional protection for
                             * echoed candidates.
                             */
                            if (
                                sentIceCandidatesRef.current.has(
                                    candidateData
                                )
                            ) {
                                console.log(
                                    "Ignoring own echoed ICE candidate"
                                );

                                return;
                            }

                            const candidate =
                                JSON.parse(
                                    candidateData
                                );

                            /*
                             * Peer connection may not exist yet.
                             */
                            if (
                                !peerConnectionRef.current
                            ) {
                                pendingIceCandidatesRef.current.push(
                                    candidate
                                );

                                console.log(
                                    "ICE candidate queued because peer connection is not ready"
                                );

                                return;
                            }

                            /*
                             * Remote description may not exist yet.
                             */
                            if (
                                !peerConnectionRef
                                    .current
                                    .remoteDescription
                            ) {
                                pendingIceCandidatesRef.current.push(
                                    candidate
                                );

                                console.log(
                                    "ICE candidate queued"
                                );

                                return;
                            }

                            try {
                                await peerConnectionRef.current.addIceCandidate(
                                    candidate
                                );

                                console.log(
                                    "Remote ICE candidate added"
                                );
                            } catch (error) {
                                console.error(
                                    "Error adding remote ICE candidate:",
                                    error
                                );
                            }

                            return;
                        }

                        /*
                         * ============================
                         * OFFER
                         * ============================
                         */

                        if (
                            signal.type ===
                            "OFFER"
                        ) {
                            const offer =
                                JSON.parse(
                                    signal.data
                                );

                            /*
                             * Ignore our own OFFER.
                             */
                            if (
                                localUserIdRef.current !== null &&
                                signal.senderId ===
                                localUserIdRef.current
                            ) {
                                console.log(
                                    "Ignoring own OFFER"
                                );

                                return;
                            }

                            if (
                                !peerConnectionRef.current
                            ) {
                                console.error(
                                    "Peer connection not ready for OFFER"
                                );

                                return;
                            }

                            const peerConnection =
                                peerConnectionRef.current;

                            try {
                                /*
                                 * Set remote OFFER.
                                 */
                                await peerConnection.setRemoteDescription(
                                    new RTCSessionDescription(
                                        offer
                                    )
                                );

                                console.log(
                                    "Remote OFFER set successfully"
                                );

                                /*
                                 * Apply queued ICE candidates.
                                 */
                                if (
                                    pendingIceCandidatesRef
                                        .current
                                        .length > 0
                                ) {
                                    const queuedCandidates =
                                        pendingIceCandidatesRef.current;

                                    pendingIceCandidatesRef.current =
                                        [];

                                    for (
                                        const candidate of queuedCandidates
                                        ) {
                                        try {
                                            await peerConnection.addIceCandidate(
                                                candidate
                                            );

                                            console.log(
                                                "Queued ICE candidate added"
                                            );
                                        } catch (
                                            error
                                            ) {
                                            console.error(
                                                "Error adding queued ICE candidate:",
                                                error
                                            );
                                        }
                                    }
                                }

                                /*
                                 * Create ANSWER.
                                 */
                                const answer =
                                    await peerConnection.createAnswer();

                                await peerConnection.setLocalDescription(
                                    answer
                                );

                                if (
                                    webRTCSocketRef.current &&
                                    webRTCSocketRef.current.connected
                                ) {
                                    webRTCSocketRef.current.publish(
                                        {
                                            destination:
                                                `/app/projects/${projectId}/meeting/${selectedMeetingId}/signal`,

                                            body: JSON.stringify(
                                                {
                                                    type: "ANSWER",
                                                    data: JSON.stringify(
                                                        answer
                                                    )
                                                }
                                            )
                                        }
                                    );

                                    console.log(
                                        "WebRTC ANSWER sent"
                                    );
                                }
                            } catch (error) {
                                console.error(
                                    "Error handling WebRTC OFFER:",
                                    error
                                );
                            }

                            return;
                        }

                        /*
                         * ============================
                         * ANSWER
                         * ============================
                         */

                        if (
                            signal.type ===
                            "ANSWER"
                        ) {
                            const answer =
                                JSON.parse(
                                    signal.data
                                );

                            /*
                             * Ignore our own ANSWER.
                             */
                            if (
                                localUserIdRef.current !== null &&
                                signal.senderId ===
                                localUserIdRef.current
                            ) {
                                console.log(
                                    "Ignoring own ANSWER"
                                );

                                return;
                            }

                            if (
                                !peerConnectionRef.current
                            ) {
                                return;
                            }

                            const peerConnection =
                                peerConnectionRef.current;

                            try {
                                /*
                                 * ANSWER is only valid when
                                 * we created a local OFFER.
                                 */
                                if (
                                    peerConnection.signalingState !==
                                    "have-local-offer"
                                ) {
                                    console.log(
                                        "Ignoring ANSWER because peer connection is not waiting for one"
                                    );

                                    return;
                                }

                                await peerConnection.setRemoteDescription(
                                    new RTCSessionDescription(
                                        answer
                                    )
                                );

                                console.log(
                                    "Remote ANSWER set successfully"
                                );

                                /*
                                 * Apply queued ICE candidates.
                                 */
                                if (
                                    pendingIceCandidatesRef
                                        .current
                                        .length > 0
                                ) {
                                    const queuedCandidates =
                                        pendingIceCandidatesRef.current;

                                    pendingIceCandidatesRef.current =
                                        [];

                                    for (
                                        const candidate of queuedCandidates
                                        ) {
                                        try {
                                            await peerConnection.addIceCandidate(
                                                candidate
                                            );

                                            console.log(
                                                "Queued ICE candidate added"
                                            );
                                        } catch (
                                            error
                                            ) {
                                            console.error(
                                                "Error adding queued ICE candidate:",
                                                error
                                            );
                                        }
                                    }
                                }
                            } catch (error) {
                                console.error(
                                    "Error handling WebRTC ANSWER:",
                                    error
                                );
                            }

                            return;
                        }
                    } catch (error) {
                        console.error(
                            "Error processing WebRTC signal:",
                            error
                        );
                    }
                }
            );

            console.log(
                "Subscribed to WebRTC meeting:",
                selectedMeetingId
            );

            /*
             * ============================
             * SEND READY
             * ============================
             *
             * Subscription is now active.
             */
            if (!readySentRef.current) {
                client.publish(
                    {
                        destination:
                            `/app/projects/${projectId}/meeting/${selectedMeetingId}/signal`,

                        body: JSON.stringify(
                            {
                                type: "READY",
                                data:
                                readyTokenRef.current
                            }
                        )
                    }
                );

                readySentRef.current = true;

                console.log(
                    "WebRTC READY sent"
                );
            }
        };

        client.onStompError = (
            frame
        ) => {
            console.error(
                "WebRTC STOMP error:",
                frame.headers["message"]
            );
        };

        client.onWebSocketError = (
            error
        ) => {
            console.error(
                "WebRTC WebSocket error:",
                error
            );
        };

        webRTCSocketRef.current =
            client;

        client.activate();

        return () => {
            client.deactivate();

            webRTCSocketRef.current =
                null;

            setWebRTCSocketConnected(
                false
            );

            console.log(
                "WebRTC WebSocket disconnected"
            );
        };
    }, [
        inMeeting,
        selectedMeetingId,
        projectId
    ]);

    /*
     * ============================
     * CREATE RTCPeerConnection
     * ============================
     */

    useEffect(() => {
        if (
            !inMeeting ||
            !localStream ||
            !webRTCSocketConnected
        ) {
            return;
        }

        const peerConnection =
            new RTCPeerConnection(
                ICE_SERVERS
            );

        peerConnectionRef.current =
            peerConnection;

        /*
         * Reset signaling state.
         */
        localUserIdRef.current = null;
        remoteUserIdRef.current = null;
        offerCreatedRef.current = false;

        sentIceCandidatesRef.current.clear();

        pendingIceCandidatesRef.current =
            [];

        /*
         * Add local media tracks.
         */
        localStream
            .getTracks()
            .forEach((track) => {
                peerConnection.addTrack(
                    track,
                    localStream
                );
            });

        console.log(
            "Local media tracks added to peer connection"
        );

        /*
         * ============================
         * REMOTE MEDIA
         * ============================
         */

        peerConnection.ontrack = (
            event
        ) => {
            console.log(
                "Remote media track received"
            );

            const [
                remoteStream
            ] = event.streams;

            const remoteVideo =
                document.getElementById(
                    "remoteVideo"
                );

            if (remoteVideo) {
                remoteVideo.srcObject =
                    remoteStream;

                console.log(
                    "Remote video stream attached"
                );
            }
        };

        /*
         * ============================
         * ICE CANDIDATE
         * ============================
         */

        peerConnection.onicecandidate = (
            event
        ) => {
            if (!event.candidate) {
                return;
            }

            if (
                webRTCSocketRef.current &&
                webRTCSocketRef.current.connected
            ) {
                const candidateData =
                    JSON.stringify(
                        event.candidate
                    );

                /*
                 * Remember our candidate so
                 * the echoed copy can be ignored.
                 */
                sentIceCandidatesRef.current.add(
                    candidateData
                );

                webRTCSocketRef.current.publish(
                    {
                        destination:
                            `/app/projects/${projectId}/meeting/${selectedMeetingId}/signal`,

                        body: JSON.stringify(
                            {
                                type:
                                    "ICE_CANDIDATE",

                                data:
                                candidateData
                            }
                        )
                    }
                );

                console.log(
                    "WebRTC ICE candidate sent"
                );
            }
        };

        /*
         * ============================
         * CREATE OFFER
         * ============================
         *
         * Only the participant with the
         * smaller user ID creates the OFFER.
         *
         * This completely removes the
         * simultaneous OFFER collision.
         */

        const createOffer = async () => {
            if (
                offerCreatedRef.current
            ) {
                return;
            }

            if (
                !peerConnectionRef.current
            ) {
                return;
            }

            if (
                !webRTCSocketRef.current ||
                !webRTCSocketRef.current.connected
            ) {
                return;
            }

            const localUserId =
                localUserIdRef.current;

            const remoteUserId =
                remoteUserIdRef.current;

            if (
                localUserId === null ||
                remoteUserId === null
            ) {
                console.log(
                    "Waiting for both WebRTC user IDs"
                );

                return;
            }

            /*
             * Smaller user ID becomes the caller.
             */
            if (
                localUserId >=
                remoteUserId
            ) {
                console.log(
                    "This participant will wait for the remote OFFER"
                );

                return;
            }

            /*
             * Mark immediately to prevent
             * duplicate offers.
             */
            offerCreatedRef.current =
                true;

            try {
                const offer =
                    await peerConnection.createOffer();

                await peerConnection.setLocalDescription(
                    offer
                );

                webRTCSocketRef.current.publish(
                    {
                        destination:
                            `/app/projects/${projectId}/meeting/${selectedMeetingId}/signal`,

                        body: JSON.stringify(
                            {
                                type: "OFFER",

                                data: JSON.stringify(
                                    offer
                                )
                            }
                        )
                    }
                );

                console.log(
                    "WebRTC OFFER sent by deterministic caller"
                );
            } catch (error) {
                /*
                 * Allow retry if offer creation
                 * itself failed.
                 */
                offerCreatedRef.current =
                    false;

                console.error(
                    "Error creating WebRTC OFFER:",
                    error
                );
            }
        };

        /*
         * Store function in ref so the
         * STOMP READY handler can call it.
         */
        maybeCreateOfferRef.current =
            createOffer;

        console.log(
            "WebRTC peer connection created"
        );

        /*
         * READY may have arrived before
         * the peer connection was created.
         *
         * Check once now.
         */
        createOffer();

        /*
         * ============================
         * CLEANUP
         * ============================
         */

        return () => {
            if (
                maybeCreateOfferRef.current ===
                createOffer
            ) {
                maybeCreateOfferRef.current =
                    null;
            }

            peerConnection.close();

            peerConnectionRef.current =
                null;

            localUserIdRef.current =
                null;

            remoteUserIdRef.current =
                null;

            offerCreatedRef.current =
                false;

            sentIceCandidatesRef.current.clear();

            pendingIceCandidatesRef.current =
                [];

            console.log(
                "WebRTC peer connection closed"
            );
        };
    }, [
        inMeeting,
        localStream,
        webRTCSocketConnected,
        projectId,
        selectedMeetingId
    ]);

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

            setMeetings(data);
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

            setMeetings(data);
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

            const data =
                await apiRequest(
                    `/api/projects/${projectId}/meetings`
                );

            setMeetings(data);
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

            setMeetings(data);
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
        if (localStream) {
            localStream
                .getTracks()
                .forEach((track) => {
                    track.stop();
                });
        }

        if (peerConnectionRef.current) {
            peerConnectionRef.current.close();

            peerConnectionRef.current =
                null;
        }

        if (webRTCSocketRef.current) {
            webRTCSocketRef.current.deactivate();

            webRTCSocketRef.current =
                null;
        }

        const remoteVideo =
            document.getElementById(
                "remoteVideo"
            );

        if (remoteVideo) {
            remoteVideo.srcObject = null;
        }

        const localVideo =
            localVideoRef.current;

        if (localVideo) {
            localVideo.srcObject = null;
        }

        maybeCreateOfferRef.current =
            null;

        readyTokenRef.current =
            null;

        localUserIdRef.current =
            null;

        remoteUserIdRef.current =
            null;

        offerCreatedRef.current =
            false;

        readySentRef.current =
            false;

        sentIceCandidatesRef.current.clear();

        pendingIceCandidatesRef.current =
            [];

        setWebRTCSocketConnected(
            false
        );

        setLocalStream(null);
        setInMeeting(false);
        setSelectedMeetingId(null);

        console.log(
            "Left WebRTC meeting"
        );
    };

    /*
     * ============================
     * ERROR DISPLAY
     * ============================
     */

    if (error) {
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

                {meetings.length === 0 ? (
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
                                border: "1px solid #ccc",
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
                                        onClick={() => {
                                            setSelectedMeetingId(
                                                meeting.id
                                            );
                                            setInMeeting(true);
                                        }}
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
                                selectedMeetingId ===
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
                                                        selectedMeetingId
                                                    }
                                                </p>
                                            </div>

                                            <span
                                                style={{
                                                    fontSize:
                                                        "13px"
                                                }}
                                            >
                                            {webRTCSocketConnected
                                                ? "● Connected"
                                                : "○ Connecting..."}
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