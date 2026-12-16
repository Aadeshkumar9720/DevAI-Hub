
import {
    useEffect,
    useState,
    useRef
} from "react";

import {
    useNavigate,
    useLocation
} from "react-router-dom";

import { apiRequest } from "../api/api";
import { createChatSocket } from "../api/chatSocket";

import {
    getChatPath,
    parseChatRoute
} from "../routes/nestedRoutes";

// Merge messages without creating duplicates.
function mergeMessages(current, incoming) {

    const messageMap = new Map();

    for (const message of current) {
        messageMap.set(String(message.id), message);
    }

    for (const message of incoming) {

        const id = String(message.id);
        const previous = messageMap.get(id);

        messageMap.set(id, {
            ...previous,
            ...message,
            read: Boolean(previous?.read || message.read)
        });
    }

    return Array.from(messageMap.values()).sort(
        (a, b) => Number(a.id) - Number(b.id)
    );
}

// ==========================================
// INDIVIDUAL CONVERSATION
// ==========================================

function ConversationPanel({
                               projectId,
                               conversation,
                               onBack
                           }) {

    const conversationId = conversation.id;

    const [messages, setMessages] = useState([]);
    const [messageContent, setMessageContent] = useState("");
    const [loading, setLoading] = useState(true);
    const [sending, setSending] = useState(false);
    const [error, setError] = useState("");
    const [socketConnected, setSocketConnected] =
        useState(false);

    const mounted = useRef(false);
    const sendingRef = useRef(false);
    const historyRequest = useRef(null);

    const endpoint =
        `/api/projects/${projectId}/chat/conversations/${conversationId}/messages`;

    // ======================================
    // LOAD HISTORY AND CONNECT WEBSOCKET
    // ======================================

    useEffect(() => {

        mounted.current = true;

        let active = true;
        let subscription = null;

        const loadMessages = async () => {

            historyRequest.current?.abort();

            const controller = new AbortController();

            historyRequest.current = controller;

            try {

                const data = await apiRequest(
                    endpoint,
                    {
                        signal: controller.signal
                    }
                );

                if (
                    active &&
                    !controller.signal.aborted
                ) {

                    setMessages(current =>
                        mergeMessages(current, data)
                    );

                    setLoading(false);
                }

            } catch (error) {

                if (
                    active &&
                    !controller.signal.aborted
                ) {

                    setError(error.message);
                    setLoading(false);
                }
            }
        };

        const token = localStorage.getItem("token");

        if (!token) {

            setError("Authentication required.");
            setLoading(false);

            return () => {
                active = false;
                mounted.current = false;
            };
        }

        const client = createChatSocket(token);

        client.onConnect = () => {

            if (!active) {
                return;
            }

            setSocketConnected(true);

            subscription = client.subscribe(
                `/topic/chat/${conversationId}`,
                frame => {

                    if (!active) {
                        return;
                    }

                    try {

                        const newMessage =
                            JSON.parse(frame.body);

                        setMessages(current =>
                            mergeMessages(
                                current,
                                [newMessage]
                            )
                        );

                    } catch (error) {

                        console.error(
                            "Invalid chat message:",
                            error
                        );
                    }
                }
            );

            console.log(
                "Subscribed to chat conversation:",
                conversationId
            );

            // Refresh history after subscribing,
            // including after reconnection.
            loadMessages();
        };

        client.onStompError = frame => {

            if (active) {

                setSocketConnected(false);

                console.error(
                    "Chat WebSocket error:",
                    frame.headers["message"]
                );
            }
        };

        client.onWebSocketError = error => {

            if (active) {

                setSocketConnected(false);

                console.error(
                    "Chat connection error:",
                    error
                );
            }
        };

        client.onWebSocketClose = () => {

            subscription = null;

            if (active) {
                setSocketConnected(false);
            }
        };

        // REST history remains available even
        // while the WebSocket is connecting.
        loadMessages();

        client.activate();

        return () => {

            active = false;
            mounted.current = false;

            historyRequest.current?.abort();

            if (subscription && client.connected) {
                subscription.unsubscribe();
            }

            client.deactivate();

            console.log(
                "Closed chat conversation:",
                conversationId
            );
        };

    }, [endpoint, conversationId]);

    // ======================================
    // SEND MESSAGE
    // ======================================

    const handleSendMessage = async event => {

        event.preventDefault();

        const content = messageContent.trim();

        if (!content || sendingRef.current) {
            return;
        }

        sendingRef.current = true;

        setSending(true);
        setError("");

        try {

            const response = await apiRequest(
                endpoint,
                {
                    method: "POST",
                    body: JSON.stringify({
                        content
                    })
                }
            );

            if (!mounted.current) {
                return;
            }

            // REST response and WebSocket broadcast
            // may contain the same message.
            if (response?.id != null) {

                setMessages(current =>
                    mergeMessages(
                        current,
                        [response]
                    )
                );
            }

            setMessageContent("");

        } catch (error) {

            if (mounted.current) {
                setError(error.message);
            }

        } finally {

            sendingRef.current = false;

            if (mounted.current) {
                setSending(false);
            }
        }
    };

    // ======================================
    // CONVERSATION UI
    // ======================================

    return (
        <div>

            <button onClick={onBack}>
                Back to Conversations
            </button>

            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    marginTop: "16px"
                }}
            >

                <h3>{conversation.name}</h3>

                <span
                    style={{
                        color: socketConnected
                            ? "green"
                            : "#777"
                    }}
                >
                    {socketConnected
                        ? "● Connected"
                        : "○ Disconnected"}
                </span>

            </div>

            <p>
                Type: {conversation.type}
            </p>

            {error && (
                <p style={{ color: "red" }}>
                    {error}
                </p>
            )}

            <div
                style={{
                    minHeight: "320px",
                    maxHeight: "400px",
                    overflowY: "auto",
                    border: "1px solid #eee",
                    padding: "12px",
                    marginBottom: "12px"
                }}
            >

                {loading ? (

                    <p>Loading messages...</p>

                ) : messages.length === 0 ? (

                    !error && <p>No messages found.</p>

                ) : (

                    messages.map(message => (

                        <div
                            key={message.id}
                            style={{
                                marginBottom: "14px",
                                paddingBottom: "10px",
                                borderBottom: "1px solid #eee"
                            }}
                        >

                            <strong>
                                {message.senderName}
                            </strong>

                            <p
                                style={{
                                    margin: "4px 0",
                                    whiteSpace: "pre-wrap",
                                    overflowWrap: "anywhere"
                                }}
                            >
                                {message.content}
                            </p>

                            <small>
                                {message.sentAt}
                            </small>

                        </div>
                    ))
                )}

            </div>

            <form
                onSubmit={handleSendMessage}
                style={{
                    display: "flex",
                    gap: "8px"
                }}
            >

                <input
                    type="text"
                    placeholder="Type a message"
                    value={messageContent}
                    disabled={sending}
                    onChange={event =>
                        setMessageContent(
                            event.target.value
                        )
                    }
                    style={{
                        flex: 1,
                        minWidth: 0,
                        padding: "10px"
                    }}
                />

                <button
                    type="submit"
                    disabled={
                        sending ||
                        !messageContent.trim()
                    }
                >
                    {sending ? "Sending..." : "Send"}
                </button>

            </form>

        </div>
    );
}

// ==========================================
// MAIN CHAT COMPONENT
// ==========================================

function Chat({ projectId }) {

    const navigate = useNavigate();
    const location = useLocation();

    const route = parseChatRoute(
        location.pathname,
        projectId
    );

    const { mode, conversationId } = route;

    const [conversations, setConversations] =
        useState([]);

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [reloadKey, setReloadKey] = useState(0);

    // ======================================
    // LOAD AVAILABLE CONVERSATIONS
    // ======================================

    useEffect(() => {

        const controller = new AbortController();

        let active = true;

        const loadConversations = async () => {

            setLoading(true);
            setError("");
            setConversations([]);

            try {

                const data = await apiRequest(
                    `/api/projects/${projectId}/chat/conversations`,
                    {
                        signal: controller.signal
                    }
                );

                if (
                    active &&
                    !controller.signal.aborted
                ) {
                    setConversations(data);
                }

            } catch (error) {

                if (
                    active &&
                    !controller.signal.aborted
                ) {
                    setError(error.message);
                }

            } finally {

                if (
                    active &&
                    !controller.signal.aborted
                ) {
                    setLoading(false);
                }
            }
        };

        loadConversations();

        return () => {

            active = false;

            controller.abort();
        };

    }, [projectId, reloadKey]);

    // ======================================
    // NAVIGATION
    // ======================================

    const openChatHome = () => {

        navigate(
            getChatPath(projectId)
        );
    };

    const openConversation = id => {

        const path = getChatPath(
            projectId,
            id
        );

        if (path && path !== location.pathname) {
            navigate(path);
        }
    };

    // ======================================
    // CONVERSATION VALIDATION
    // ======================================

    const selectedConversation =
        conversations.find(
            conversation =>
                Number(conversation.id) ===
                conversationId
        );

    // ======================================
    // MAIN UI
    // ======================================

    return (
        <div style={{ maxWidth: "1000px" }}>

            <h2>Project Chat</h2>

            {mode === "invalid" ? (

                <div>

                    <h3>Invalid conversation route</h3>

                    <p>
                        The requested conversation URL
                        is invalid.
                    </p>

                    <button onClick={openChatHome}>
                        Back to Conversations
                    </button>

                </div>

            ) : loading ? (

                <p>Loading conversations...</p>

            ) : error ? (

                <div>

                    <p style={{ color: "red" }}>
                        {error}
                    </p>

                    <button
                        onClick={() =>
                            setReloadKey(key => key + 1)
                        }
                    >
                        Retry
                    </button>

                </div>

            ) : (

                <div
                    style={{
                        display: "grid",
                        gridTemplateColumns:
                            "280px minmax(0, 1fr)",
                        gap: "16px",
                        minHeight: "500px"
                    }}
                >

                    {/* CONVERSATION LIST */}

                    <div
                        style={{
                            border: "1px solid #ccc",
                            borderRadius: "8px",
                            padding: "12px"
                        }}
                    >

                        <h3>Conversations</h3>

                        {conversations.length === 0 ? (

                            <p>No conversations found.</p>

                        ) : (

                            conversations.map(
                                conversation => {

                                    const selected =
                                        Number(conversation.id) ===
                                        conversationId;

                                    return (
                                        <button
                                            key={conversation.id}
                                            onClick={() =>
                                                openConversation(
                                                    conversation.id
                                                )
                                            }
                                            style={{
                                                display: "block",
                                                width: "100%",
                                                textAlign: "left",
                                                padding: "10px",
                                                marginBottom: "8px",
                                                cursor: "pointer",
                                                border: selected
                                                    ? "2px solid #333"
                                                    : "1px solid #ccc",
                                                borderRadius: "6px",
                                                backgroundColor: selected
                                                    ? "#f0f0f0"
                                                    : "#fff"
                                            }}
                                        >

                                            <strong>
                                                {conversation.name}
                                            </strong>

                                            <br />

                                            <small>
                                                Type: {conversation.type}
                                            </small>

                                        </button>
                                    );
                                }
                            )
                        )}

                    </div>

                    {/* SELECTED CONVERSATION */}

                    <div
                        style={{
                            border: "1px solid #ccc",
                            borderRadius: "8px",
                            padding: "16px"
                        }}
                    >

                        {mode === "list" ? (

                            <div>

                                <h3>Select a conversation</h3>

                                <p>
                                    Choose a conversation
                                    to view messages.
                                </p>

                            </div>

                        ) : !selectedConversation ? (

                            <div>

                                <h3>Conversation unavailable</h3>

                                <p>
                                    The conversation does not
                                    exist or you do not have
                                    access to it.
                                </p>

                                <button onClick={openChatHome}>
                                    Back to Conversations
                                </button>

                            </div>

                        ) : (

                            <ConversationPanel
                                key={`${projectId}-${conversationId}`}
                                projectId={projectId}
                                conversation={selectedConversation}
                                onBack={openChatHome}
                            />

                        )}

                    </div>

                </div>
            )}

        </div>
    );
}

export default Chat;
