import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import Panel from "../components/ui/Panel";
import EmptyState from "../components/ui/EmptyState";
import TicketSelector from "../components/events/TicketSelector";
import { api } from "../lib/client";
import { formatDateTime, formatMoney } from "../lib/format";
import { useAuth } from "../context/AuthContext";

export default function EventDetailPage() {
  const { eventId } = useParams();
  const navigate = useNavigate();
  const { auth } = useAuth();
  const [event, setEvent] = useState(null);
  const [error, setError] = useState("");
  const [booking, setBooking] = useState({ ticketId: "", quantity: 1, paymentMethod: "CREDIT_CARD" });
  const [result, setResult] = useState(null);

  useEffect(() => {
    async function load() {
      try {
        const response = await api.events.detail(eventId);
        setEvent(response.data);
        if (response.data.tickets?.[0]) {
          setBooking((current) => ({ ...current, ticketId: String(response.data.tickets[0].id) }));
        }
      } catch (loadError) {
        setError(loadError.message);
      }
    }

    void load();
  }, [eventId]);

  async function submitBooking(eventSubmit) {
    eventSubmit.preventDefault();
    if (!auth) {
      navigate("/auth");
      return;
    }

    try {
      const response = await api.bookings.create(
        {
          ticketId: Number(booking.ticketId),
          quantity: Number(booking.quantity),
          paymentMethod: booking.paymentMethod
        },
        auth
      );
      setResult(response.data);
    } catch (submitError) {
      setError(submitError.message);
    }
  }

  if (error && !event) {
    return <EmptyState title="Impossible de charger l’événement" text={error} />;
  }

  if (!event) {
    return <EmptyState title="Chargement" text="Récupération du détail événement..." />;
  }

  return (
    <div className="page-grid detail-layout">
      <section className="event-hero">
        <div
          className="event-hero-media"
          style={{
            backgroundImage: `linear-gradient(180deg, rgba(17,20,27,0.08), rgba(17,20,27,0.82)), url(${event.imageUrl || fallbackImage(event.id)})`
          }}
        >
          <div className="event-hero-overlay">
            <div className="chip-row">
              <span className="chip">{event.category}</span>
              <span className="chip chip-success">{event.status}</span>
            </div>
            <h3>{event.title}</h3>
            <p>{event.description || "Un événement géré sur la plateforme complète Eventbrite."}</p>
          </div>
        </div>
        <div className="event-facts">
          <article><strong>{formatDateTime(event.startDate)}</strong><span>Début</span></article>
          <article><strong>{event.city || event.location}</strong><span>Destination</span></article>
          <article><strong>{event.totalTicketsAvailable || 0}</strong><span>Places restantes</span></article>
          <article><strong>{event.organizer?.organizationName || "Eventbrite"}</strong><span>Organisateur</span></article>
        </div>
      </section>

      <Panel title="Tickets disponibles" subtitle="Sélectionne un billet, une quantité et une méthode de paiement pour réserver.">
        <TicketSelector
          onChange={(ticketId) => setBooking((current) => ({ ...current, ticketId }))}
          tickets={event.tickets || []}
          value={booking.ticketId}
        />
      </Panel>

      <Panel title="Réserver" subtitle="La réservation crée aussi un paiement PENDING côté backend.">
        <form className="stack-form" onSubmit={submitBooking}>
          <div className="input-grid">
            <label>
              Quantité
              <input
                max="10"
                min="1"
                onChange={(eventChange) => setBooking((current) => ({ ...current, quantity: eventChange.target.value }))}
                type="number"
                value={booking.quantity}
              />
            </label>
            <label>
              Paiement
              <select
                onChange={(eventChange) => setBooking((current) => ({ ...current, paymentMethod: eventChange.target.value }))}
                value={booking.paymentMethod}
              >
                <option value="CREDIT_CARD">Carte bancaire</option>
                <option value="BANK_TRANSFER">Virement</option>
                <option value="CASH">Espèces</option>
              </select>
            </label>
          </div>
          <button className="btn btn-primary" type="submit">
            {auth ? "Créer la réservation" : "Se connecter pour réserver"}
          </button>
          {error ? <p className="error-text">{error}</p> : null}
        </form>
      </Panel>

      <Panel title="Panorama" subtitle="Une lecture rapide des tarifs et du contexte de l’événement.">
        <div className="cards-grid compact">
          {(event.tickets || []).map((ticket) => (
            <article className="mini-card" key={ticket.id}>
              <h4>{ticket.name}</h4>
              <p>{ticket.description || "Ticket accès général"}</p>
              <div className="meta-grid single">
                <span>{formatMoney(ticket.price)}</span>
                <span>{ticket.quantityAvailable} restants</span>
                <span>{ticket.isAvailable ? "En vente" : "Indisponible"}</span>
              </div>
            </article>
          ))}
        </div>
      </Panel>

      {result ? (
        <Panel title="Réservation créée" subtitle="Passe ensuite sur ton dashboard pour confirmer le paiement ou suivre le QR code.">
          <div className="meta-grid single">
            <span>Référence</span>
            <strong>{result.bookingReference}</strong>
            <span>Montant</span>
            <strong>{formatMoney(result.totalPrice)}</strong>
            <span>QR code</span>
            <strong>{result.qrCode}</strong>
          </div>
        </Panel>
      ) : null}
    </div>
  );
}

function fallbackImage(seed) {
  return `https://images.unsplash.com/photo-1511578314322-379afb476865?auto=format&fit=crop&w=1400&q=80&sig=${seed}`;
}
