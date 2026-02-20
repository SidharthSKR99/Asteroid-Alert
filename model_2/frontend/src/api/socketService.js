import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

class WebSocketService {
    constructor() {
        this.client = new Client({
            webSocketFactory: () => new SockJS(import.meta.env.VITE_WS_URL || 'http://localhost:8080/ws'),
            connectHeaders: this._getAuthHeaders(),
            reconnectDelay: 5000,
            heartbeatIncoming: 4000,
            heartbeatOutgoing: 4000,
            debug: (str) => {
                console.log('[WS Debug]:', str);
            }
        });

        this.client.onConnect = this.onConnect.bind(this);
        this.client.onStompError = this.onStompError.bind(this);
        this.subscribers = new Map();
    }

    _getAuthHeaders() {
        const token = localStorage.getItem('token');
        return token ? { Authorization: `Bearer ${token}` } : {};
    }

    activate() {
        console.log("Activating WebSocket connection...");
        this.client.activate();
    }

    deactivate() {
        this.client.deactivate();
    }

    onConnect(frame) {
        console.log('Connected to WebSocket');
        // Resubscribe to existing topics on reconnect
        this.subscribers.forEach((callback, destination) => {
            this.client.subscribe(destination, (message) => {
                callback(JSON.parse(message.body));
            });
        });
    }

    onStompError(frame) {
        console.error('Broker reported error: ' + frame.headers['message']);
        console.error('Additional details: ' + frame.body);
    }

    subscribe(destination, callback) {
        console.log(`Subscribing to ${destination}`);
        this.subscribers.set(destination, callback);

        if (this.client.connected) {
            return this.client.subscribe(destination, (message) => {
                callback(JSON.parse(message.body));
            });
        }
    }
}

const socketService = new WebSocketService();
export default socketService;
