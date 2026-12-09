import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";
import { createChatSocket } from "../api/chatSocket";

function Chat({ projectId }) {
    const [conversations, setConversations] = useState([]);
    const [selectedConversationId, setSelectedConversationId] =
        useState(null);
    const [error, setError] = useState("");
    const [messages, setMessages] = useState([]);
    const [messageContent, setMessageContent] = useState("");
    const [socketConnected, setSocketConnected] = useState(false);
    const [chatClient, setChatClient] = useState(null);

    useEffect(() => {
        const loadConversations = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/chat/conversations`
                );

                setConversations(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadConversations();
    }, [projectId]);

    useEffect(() => {
        if (!selectedConversationId) {
            return;
        }

        const loadMessages = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/chat/conversations/${selectedConversationId}/messages`
                );

                setMessages(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadMessages();
    }, [projectId, selectedConversationId]);

    const handleSendMessage = async (event) => {
        event.preventDefault();

        if (
            !selectedConversationId ||
            !messageContent.trim()
        ) {
            return;
        }

        try {
            await apiRequest(
                `/api/projects/${projectId}/chat/conversations/${selectedConversationId}/messages`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        content: messageContent.trim()
                    })
                }
            );

            setMessageContent("");

            const data = await apiRequest(
                `/api/projects/${projectId}/chat/conversations/${selectedConversationId}/messages`
            );

            setMessages(data);
        } catch (error) {
            setError(error.message);
        }
    };

    useEffect(() => {
        const token = localStorage.getItem("token");

        if (!token) {
            return;
        }

        const client = createChatSocket(token);

        client.onConnect = () => {
            console.log("Chat WebSocket connected");
            setSocketConnected(true);
            setChatClient(client);
        };

        client.onStompError = (frame) => {
            console.error(
                "Chat WebSocket error:",
                frame.headers["message"]
            );
        };

        client.onWebSocketError = (error) => {
            console.error(
                "Chat WebSocket connection error:",
                error
            );
        };

        client.activate();

        return () => {
            client.deactivate();
            setSocketConnected(false);
            setChatClient(null);
        };
    }, []);

    useEffect(() => {
        if (!chatClient || !selectedConversationId) {
            return;
        }

        const subscription = chatClient.subscribe(
            `/topic/chat/${selectedConversationId}`,
            (message) => {
                const newMessage = JSON.parse(message.body);

                setMessages((currentMessages) => {
                    const alreadyExists = currentMessages.some(
                        (item) => item.id === newMessage.id
                    );

                    if (alreadyExists) {
                        return currentMessages;
                    }

                    return [
                        ...currentMessages,
                        newMessage
                    ];
                });
            }
        );

        console.log(
            "Subscribed to chat conversation:",
            selectedConversationId
        );

        return () => {
            subscription.unsubscribe();

            console.log(
                "Unsubscribed from chat conversation:",
                selectedConversationId
            );
        };
    }, [chatClient, selectedConversationId]);

    if (error) {
        return (
            <div>
                <p>{error}</p>
            </div>
        );
    }

    return (
        <div
            style={{
                maxWidth: "1000px"
            }}
        >
            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    marginBottom: "16px"
                }}
            >
                <h2
                    style={{
                        margin: "0"
                    }}
                >
                    Project Chat
                </h2>

                <span>
                    {socketConnected
                        ? "● Connected"
                        : "○ Connecting..."}
                </span>
            </div>

            <div
                style={{
                    display: "grid",
                    gridTemplateColumns:
                        "280px 1fr",
                    gap: "16px",
                    minHeight: "500px"
                }}
            >
                <div
                    style={{
                        border: "1px solid #ccc",
                        borderRadius: "8px",
                        padding: "12px"
                    }}
                >
                    <h3
                        style={{
                            marginTop: "0"
                        }}
                    >
                        Conversations
                    </h3>

                    {conversations.length === 0 ? (
                        <p>
                            No conversations found.
                        </p>
                    ) : (
                        conversations.map(
                            (conversation) => (
                                <button
                                    key={
                                        conversation.id
                                    }
                                    onClick={() => {
                                        setSelectedConversationId(
                                            conversation.id
                                        );
                                        setMessages([]);
                                    }}
                                    style={{
                                        display: "block",
                                        width: "100%",
                                        textAlign:
                                            "left",
                                        padding: "10px",
                                        marginBottom:
                                            "8px",
                                        cursor:
                                            "pointer",
                                        border:
                                            selectedConversationId ===
                                            conversation.id
                                                ? "2px solid #333"
                                                : "1px solid #ccc",
                                        borderRadius:
                                            "6px",
                                        backgroundColor:
                                            selectedConversationId ===
                                            conversation.id
                                                ? "#f0f0f0"
                                                : "#fff"
                                    }}
                                >
                                    <strong>
                                        {
                                            conversation.name
                                        }
                                    </strong>

                                    <br />

                                    <small>
                                        Type:{" "}
                                        {
                                            conversation.type
                                        }
                                    </small>
                                </button>
                            )
                        )
                    )}
                </div>

                <div
                    style={{
                        border: "1px solid #ccc",
                        borderRadius: "8px",
                        padding: "16px",
                        display: "flex",
                        flexDirection: "column"
                    }}
                >
                    {!selectedConversationId ? (
                        <div>
                            <h3>
                                Select a conversation
                            </h3>

                            <p>
                                Choose a conversation
                                from the left to view
                                messages.
                            </p>
                        </div>
                    ) : (
                        <>
                            <h3
                                style={{
                                    marginTop: "0",
                                    marginBottom:
                                        "16px"
                                }}
                            >
                                Messages
                            </h3>

                            <div
                                style={{
                                    flex: "1",
                                    minHeight:
                                        "320px",
                                    maxHeight:
                                        "400px",
                                    overflowY:
                                        "auto",
                                    border:
                                        "1px solid #eee",
                                    padding:
                                        "12px",
                                    marginBottom:
                                        "12px"
                                }}
                            >
                                {messages.length ===
                                0 ? (
                                    <p>
                                        No messages
                                        found.
                                    </p>
                                ) : (
                                    messages.map(
                                        (message) => (
                                            <div
                                                key={
                                                    message.id
                                                }
                                                style={{
                                                    marginBottom:
                                                        "14px",
                                                    paddingBottom:
                                                        "10px",
                                                    borderBottom:
                                                        "1px solid #eee"
                                                }}
                                            >
                                                <strong>
                                                    {
                                                        message.senderName
                                                    }
                                                </strong>

                                                <p
                                                    style={{
                                                        margin:
                                                            "4px 0"
                                                    }}
                                                >
                                                    {
                                                        message.content
                                                    }
                                                </p>

                                                <small>
                                                    {
                                                        message.sentAt
                                                    }
                                                </small>
                                            </div>
                                        )
                                    )
                                )}
                            </div>

                            <form
                                onSubmit={
                                    handleSendMessage
                                }
                                style={{
                                    display:
                                        "flex",
                                    gap: "8px"
                                }}
                            >
                                <input
                                    type="text"
                                    placeholder="Type a message..."
                                    value={
                                        messageContent
                                    }
                                    onChange={(
                                        event
                                    ) =>
                                        setMessageContent(
                                            event
                                                .target
                                                .value
                                        )
                                    }
                                    style={{
                                        flex: "1",
                                        padding:
                                            "10px"
                                    }}
                                />

                                <button
                                    type="submit"
                                    disabled={
                                        !messageContent.trim()
                                    }
                                    style={{
                                        padding:
                                            "10px 16px",
                                        cursor:
                                            messageContent.trim()
                                                ? "pointer"
                                                : "default"
                                    }}
                                >
                                    Send
                                </button>
                            </form>
                        </>
                    )}
                </div>
            </div>
        </div>
    );
}

export default Chat;