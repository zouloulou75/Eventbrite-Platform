import { formatDateTime, formatMoney } from "../../lib/format";

export default function BookingCard({ booking, onConfirm, onCancel }) {
  return (
    <article className="mini-card">
      <div className="row between wrap">
        <span className={`chip ${statusTone(booking.status)}`}>{booking.status}</span>
        <span className="chip">{booking.payment?.status || "PENDING"}</span>
      </div>
      <h4>{booking.event?.title || booking.ticket?.name}</h4>
      <p>{booking.bookingReference}</p>
      <div className="meta-grid single">
        <span>{formatMoney(booking.totalPrice)}</span>
        <span>{formatDateTime(booking.bookingDate)}</span>
        <span>{booking.ticket?.name}</span>
        <span>{booking.isCheckedIn ? "Check-in validé" : "Pas encore scanné"}</span>
      </div>
      <div className="row wrap">
        {booking.status === "PENDING" ? (
          <button className="btn btn-primary inline" onClick={onConfirm} type="button">
            Confirmer paiement
          </button>
        ) : null}
        {booking.status !== "CANCELLED" ? (
          <button className="btn btn-secondary inline" onClick={onCancel} type="button">
            Annuler
          </button>
        ) : null}
      </div>
    </article>
  );
}

function statusTone(status) {
  if (status === "CONFIRMED") {
    return "chip-success";
  }
  if (status === "CANCELLED") {
    return "chip-danger";
  }
  return "chip-warm";
}
