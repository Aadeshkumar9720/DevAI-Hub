import { Client } from "@stomp/stompjs";

const SOCKET_URL = "ws://localhost:8080/ws";

export function createWebRTCSocket(token) {
    const client = new Client({
        brokerURL: SOCKET_URL,

        connectHeaders: {
            Authorization: `Bearer ${token}`
        },

        debug: (message) => {
            console.log("WebRTC STOMP:", message);
        }
    });

    return client;
}