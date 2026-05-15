import { formatDateTime, formatMoney } from "../../lib/format";

export default function TicketSelector({ tickets, value, onChange }) {
  return (
    <div className="ticket-grid">
      {tickets.map((ticket) => (
        <label key={ticket.id} className={`ticket-option ${String(ticket.id) === String(value) ? "selected" : ""}`}>
          <input
            checked={String(ticket.id) === String(value)}
            name="ticket"
            onChange={() => onChange(String(ticket.id))}
            type="radio"
          />
          <div>
            <div className="ticket-head">
              <strong>{ticket.name}</strong>
              <span>{formatMoney(ticket.price)}</span>
            </div>
            <p>{ticket.description || "Ticket standard"}</p>
            <div className="ticket-meta">
              <span>{ticket.quantityAvailable} dispo</span>
              <span>{ticket.isAvailable ? "En vente" : "Indisponible"}</span>
              <span>Fin: {formatDateTime(ticket.saleEndDate)}</span>
            </div>
          </div>
        </label>
      ))}
    </div>
  );
}
