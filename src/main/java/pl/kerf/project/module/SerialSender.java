package pl.kerf.project.module;

import java.net.http.WebSocket;
import java.util.concurrent.CompletableFuture;

/** Wysyła ramki WebSocketa jedna po drugiej: sendText rzuca wyjątek, gdy poprzednia ramka jeszcze leci. */
final class SerialSender {
	private static final int MAX_PENDING = 100;
	private CompletableFuture<?> tail = CompletableFuture.completedFuture(null);
	private int pending;

	/** false = kolejka pełna (połączenie stoi), ramka odrzucona. */
	synchronized boolean send(WebSocket ws, String text) {
		if (this.pending >= MAX_PENDING) {
			return false;
		}

		this.pending++;
		this.tail = this.tail.handle((r, e) -> (Object) null).thenCompose(x -> ws.sendText(text, true)).whenComplete((r, e) -> this.done());
		return true;
	}

	private synchronized void done() {
		this.pending--;
	}
}
