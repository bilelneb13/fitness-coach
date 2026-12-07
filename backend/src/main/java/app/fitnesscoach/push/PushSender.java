package app.fitnesscoach.push;

/** Delivers one encrypted message to one subscription. The real one talks HTTP; tests use a fake. */
public interface PushSender {

    enum Result { DELIVERED, GONE, FAILED }

    Result send(PushSubscription subscription, String json);
}
