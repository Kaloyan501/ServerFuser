package com.kaloyandonev.serverfuser.helpers.transfer;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.MessageTypes;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Messages.TransferQuery;
import com.kaloyandonev.serverfuser.Transfers;
import java.util.concurrent.atomic.AtomicBoolean;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static com.kaloyandonev.serverfuser.Constants.LOG;
import static com.kaloyandonev.serverfuser.MessageTypes.STATUS_OK;
import static com.kaloyandonev.serverfuser.MessageTypes.statusName;

public final class TxResolver {
    private static final long DEADLINE_NS = TimeUnit.MINUTES.toNanos(10);
    private static final ScheduledExecutorService RETRY = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ServerFuser-TxResolve");
        t.setDaemon(true);
        return t;
    });

    public record Tx(long txId, UUID receiver, long deadlineNs, Runnable restore, AtomicBoolean done) {
        /** Runs the restore callback at most once: a second run would be a duplicate. */
        void restoreOnce() { if (done.compareAndSet(false, true)) restore.run(); }
    }

    public static Tx begin(long txId, UUID receiver, Runnable restore) {
        return new Tx(txId, receiver, System.nanoTime() + DEADLINE_NS, restore, new AtomicBoolean());
    }

    /** Call with the result of Transfers.register(txId). */
    public static void onResult(Tx tx, Byte status, Throwable t) {
        byte st = (t != null || status == null) ? MessageTypes.STATUS_UNKNOWN : status;
        if (st == STATUS_OK) { tx.done().set(true); return; }
        if (ambiguous(st)) { query(tx); return; }
        LOG.warn("tx {} failed ({}), restoring", tx.txId(), statusName(st));
        tx.restoreOnce();
    }

    public static boolean ambiguous(byte st) {
        return st == MessageTypes.STATUS_UNKNOWN || st == MessageTypes.STATUS_TIMEOUT;
    }

    public static void query(Tx tx) {
        if (tx.done().get()) return;
        if (System.nanoTime() - tx.deadlineNs() > 0) {
            LOG.error("[ServerFuser] tx {} unresolved after deadline, restoring (possible duplicate on {})", tx.txId(), tx.receiver());
            tx.restoreOnce();
            return;
        }
        if (!InterconnectClient.isConnected()) { retry(tx); return; }

        byte[] q;
        try {
            q = Packets.encode(new TransferQuery(new UUID(0, 0), tx.receiver(), tx.txId()));
        } catch (IOException e) {
            LOG.error("[ServerFuser] tx {}: query encode failed: {}", tx.txId(), e.toString());
            retry(tx);
            return;
        }

        Transfers.register(tx.txId()).whenComplete((ans, t) -> {
            byte a = (t != null || ans == null) ? MessageTypes.STATUS_UNKNOWN : ans;
            if (a == MessageTypes.STATUS_OK) {
                tx.done().set(true);
                LOG.info("[ServerFuser] tx {} resolved: applied on target", tx.txId());
            } else if (a == MessageTypes.STATUS_TARGET_OFFLINE || ambiguous(a)) {
                retry(tx);                                            // can't ask right now
            } else {
                LOG.info("[ServerFuser] tx {} resolved: not applied ({}), restoring", tx.txId(), statusName(a));
                tx.restoreOnce();
            }
        });
        InterconnectClient.send(q);
    }
    private static void retry(Tx tx) {
        RETRY.schedule(() -> query(tx), 5, TimeUnit.SECONDS);
    }
}
