import { Link } from "react-router-dom";
import { formatDateTime, formatMoney } from "../../lib/format";
import { MapPin, Calendar, Users, Tag } from "lucide-react";

export default function EventCard({ event }) {
  const cheapest = [...(event.tickets || [])].sort((a, b) => Number(a.price) - Number(b.price))[0];

  return (
    <article className="event-card">
      <div
        className="event-card-media"
        style={{
          backgroundImage: `linear-gradient(180deg, rgba(17,20,27,0.15), rgba(17,20,27,0.72)), url(${event.imageUrl || fallbackImage(event.id)})`
        }}
      >
        <div className="event-card-overlay">
          <span className="chip">{event.category || "GENERAL"}</span>
          <span className={`chip ${toneClass(event.status)}`}>{event.status}</span>
        </div>
      </div>
      <div className="event-card-body">
        <h4>{event.title}</h4>
        <p>{event.description || "Expérience live, billets et accès organisés depuis la plateforme."}</p>
        <div className="meta-grid">
          <span><MapPin size={13} style={{ verticalAlign: "middle", marginRight: 4, opacity: 0.7 }} />{event.city || event.location}</span>
          <span><Calendar size={13} style={{ verticalAlign: "middle", marginRight: 4, opacity: 0.7 }} />{formatDateTime(event.startDate)}</span>
          <span><Users size={13} style={{ verticalAlign: "middle", marginRight: 4, opacity: 0.7 }} />{event.totalTicketsAvailable || 0} places</span>
          <span><Tag size={13} style={{ verticalAlign: "middle", marginRight: 4, opacity: 0.7 }} />{cheapest ? formatMoney(cheapest.price) : "Prix à venir"}</span>
        </div>
        <Link className="btn btn-primary inline" to={`/events/${event.id}`}>
          Voir l’événement
        </Link>
      </div>
    </article>
  );
}

function toneClass(status) {
  if (status === "PUBLISHED") return "chip-success";
  if (status === "CANCELLED") return "chip-danger";
  return "chip-warm";
}

function fallbackImage(seed) {
  return `https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&w=1200&q=80&sig=${seed}`;
}
