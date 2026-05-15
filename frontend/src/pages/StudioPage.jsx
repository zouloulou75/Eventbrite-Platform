import { useEffect, useMemo, useState } from "react";
import Panel from "../components/ui/Panel";
import EmptyState from "../components/ui/EmptyState";
import { api } from "../lib/client";
import { formatDateTime, formatMoney, normalizePage, toApiDateTime, toDateTimeLocalValue } from "../lib/format";
import { useAuth } from "../context/AuthContext";

const emptyTicket = () => ({
  name: "",
  description: "",
  price: "",
  quantityTotal: "",
  saleStartDate: "",
  saleEndDate: ""
});

function initialEventForm() {
  return {
    id: "",
    title: "",
    description: "",
    location: "",
    address: "",
    city: "",
    startDate: "",
    endDate: "",
    category: "",
    imageUrl: "",
    maxCapacity: "",
    isPublic: true,
    tickets: [emptyTicket()]
  };
}

export default function StudioPage() {
  const { auth, profile, hasRole } = useAuth();
  const [events, setEvents] = useState([]);
  const [users, setUsers] = useState([]);
  const [selectedEventId, setSelectedEventId] = useState("");
  const [stats, setStats] = useState(null);
  const [eventBookings, setEventBookings] = useState([]);
  const [checkInCode, setCheckInCode] = useState("");
  const [message, setMessage] = useState("");
  const [eventForm, setEventForm] = useState(initialEventForm());

  const visibleEvents = useMemo(() => {
    if (hasRole("ROLE_ADMIN")) {
      return events;
    }
    const organizerId = profile?.organizer?.id;
    return events.filter((event) => event.organizer?.id === organizerId);
  }, [events, hasRole, profile?.organizer?.id]);

  useEffect(() => {
    void bootstrap();
  }, []);

  async function bootstrap() {
    try {
      const [eventsResponse, usersResponse] = await Promise.allSettled([
        api.events.list(),
        hasRole("ROLE_ADMIN") ? api.users.list(auth) : Promise.resolve({ data: [] })
      ]);

      if (eventsResponse.status === "fulfilled") {
        setEvents(normalizePage(eventsResponse.value));
      }
      if (usersResponse.status === "fulfilled") {
        setUsers(usersResponse.value.data || []);
      }
    } catch (error) {
      setMessage(error.message);
    }
  }

  async function submitEvent(event) {
    event.preventDefault();

    const body = {
      title: eventForm.title,
      description: eventForm.description,
      location: eventForm.location,
      address: eventForm.address,
      city: eventForm.city,
      startDate: toApiDateTime(eventForm.startDate),
      endDate: toApiDateTime(eventForm.endDate),
      category: eventForm.category,
      imageUrl: eventForm.imageUrl,
      maxCapacity: Number(eventForm.maxCapacity),
      isPublic: eventForm.isPublic,
      tickets: eventForm.tickets.map((ticket) => ({
        name: ticket.name,
        description: ticket.description,
        price: Number(ticket.price),
        quantityTotal: Number(ticket.quantityTotal),
        saleStartDate: toApiDateTime(ticket.saleStartDate),
        saleEndDate: toApiDateTime(ticket.saleEndDate)
      }))
    };

    try {
      if (eventForm.id) {
        await api.events.update(eventForm.id, body, auth);
      } else {
        await api.events.create(body, auth);
      }
      setEventForm(initialEventForm());
      await bootstrap();
      setMessage("Événement enregistré.");
    } catch (error) {
      setMessage(error.message);
    }
  }

  function loadIntoForm(event) {
    setEventForm({
      id: event.id,
      title: event.title || "",
      description: event.description || "",
      location: event.location || "",
      address: event.address || "",
      city: event.city || "",
      startDate: toDateTimeLocalValue(event.startDate),
      endDate: toDateTimeLocalValue(event.endDate),
      category: event.category || "",
      imageUrl: event.imageUrl || "",
      maxCapacity: String(event.maxCapacity || ""),
      isPublic: !!event.isPublic,
      tickets: (event.tickets || []).map((ticket) => ({
        name: ticket.name || "",
        description: ticket.description || "",
        price: String(ticket.price || ""),
        quantityTotal: String(ticket.quantityTotal || ""),
        saleStartDate: toDateTimeLocalValue(ticket.saleStartDate),
        saleEndDate: toDateTimeLocalValue(ticket.saleEndDate)
      }))
    });
  }

  async function removeEvent(id) {
    try {
      await api.events.remove(id, auth);
      await bootstrap();
      setMessage("Événement annulé.");
    } catch (error) {
      setMessage(error.message);
    }
  }

  async function deactivateTicket(id) {
    try {
      await api.tickets.deactivate(id, auth);
      await bootstrap();
      setMessage("Ticket désactivé.");
    } catch (error) {
      setMessage(error.message);
    }
  }

  async function fetchStats(event) {
    event.preventDefault();
    try {
      const [statsResponse, bookingsResponse] = await Promise.all([
        api.bookings.stats(selectedEventId, auth),
        api.bookings.byEvent(selectedEventId, auth)
      ]);
      setStats(statsResponse.data);
      setEventBookings(bookingsResponse.data || []);
    } catch (error) {
      setMessage(error.message);
    }
  }

  async function submitCheckIn(event) {
    event.preventDefault();
    try {
      await api.bookings.checkIn(checkInCode, auth);
      setMessage("Check-in validé.");
    } catch (error) {
      setMessage(error.message);
    }
  }

  function updateTicket(index, field, value) {
    setEventForm((current) => ({
      ...current,
      tickets: current.tickets.map((ticket, ticketIndex) =>
        ticketIndex === index ? { ...ticket, [field]: value } : ticket
      )
    }));
  }

  return (
    <div className="page-grid studio-layout">
      <Panel title="Créer ou éditer un événement" subtitle="Formulaire complet branché aux endpoints POST et PUT.">
        <form className="stack-form" onSubmit={submitEvent}>
          <div className="input-grid">
            <input placeholder="Titre" value={eventForm.title} onChange={(event) => setEventForm((current) => ({ ...current, title: event.target.value }))} />
            <input placeholder="Catégorie" value={eventForm.category} onChange={(event) => setEventForm((current) => ({ ...current, category: event.target.value }))} />
          </div>
          <textarea placeholder="Description" rows="5" value={eventForm.description} onChange={(event) => setEventForm((current) => ({ ...current, description: event.target.value }))} />
          <div className="input-grid">
            <input placeholder="Lieu" value={eventForm.location} onChange={(event) => setEventForm((current) => ({ ...current, location: event.target.value }))} />
            <input placeholder="Ville" value={eventForm.city} onChange={(event) => setEventForm((current) => ({ ...current, city: event.target.value }))} />
          </div>
          <div className="input-grid">
            <input type="datetime-local" value={eventForm.startDate} onChange={(event) => setEventForm((current) => ({ ...current, startDate: event.target.value }))} />
            <input type="datetime-local" value={eventForm.endDate} onChange={(event) => setEventForm((current) => ({ ...current, endDate: event.target.value }))} />
          </div>
          <div className="input-grid">
            <input placeholder="Adresse" value={eventForm.address} onChange={(event) => setEventForm((current) => ({ ...current, address: event.target.value }))} />
            <input placeholder="URL image" value={eventForm.imageUrl} onChange={(event) => setEventForm((current) => ({ ...current, imageUrl: event.target.value }))} />
          </div>
          <div className="input-grid">
            <input type="number" min="1" placeholder="Capacité max" value={eventForm.maxCapacity} onChange={(event) => setEventForm((current) => ({ ...current, maxCapacity: event.target.value }))} />
            <label className="toggle-row">
              <span>Événement public</span>
              <input type="checkbox" checked={eventForm.isPublic} onChange={(event) => setEventForm((current) => ({ ...current, isPublic: event.target.checked }))} />
            </label>
          </div>
          <div className="ticket-stack">
            {eventForm.tickets.map((ticket, index) => (
              <div className="ticket-editor" key={`${ticket.name}-${index}`}>
                <div className="row between">
                  <strong>Ticket {index + 1}</strong>
                  {eventForm.tickets.length > 1 ? (
                    <button
                      className="btn-link"
                      onClick={() => setEventForm((current) => ({ ...current, tickets: current.tickets.filter((_, i) => i !== index) }))}
                      type="button"
                    >
                      Retirer
                    </button>
                  ) : null}
                </div>
                <div className="input-grid">
                  <input placeholder="Nom ticket" value={ticket.name} onChange={(event) => updateTicket(index, "name", event.target.value)} />
                  <input placeholder="Prix" type="number" step="0.01" value={ticket.price} onChange={(event) => updateTicket(index, "price", event.target.value)} />
                </div>
                <textarea placeholder="Description ticket" value={ticket.description} onChange={(event) => updateTicket(index, "description", event.target.value)} />
                <div className="input-grid">
                  <input placeholder="Quantité" type="number" min="1" value={ticket.quantityTotal} onChange={(event) => updateTicket(index, "quantityTotal", event.target.value)} />
                  <div />
                </div>
                <div className="input-grid">
                  <input type="datetime-local" value={ticket.saleStartDate} onChange={(event) => updateTicket(index, "saleStartDate", event.target.value)} />
                  <input type="datetime-local" value={ticket.saleEndDate} onChange={(event) => updateTicket(index, "saleEndDate", event.target.value)} />
                </div>
              </div>
            ))}
            <button className="btn btn-secondary inline" onClick={() => setEventForm((current) => ({ ...current, tickets: [...current.tickets, emptyTicket()] }))} type="button">
              Ajouter un ticket
            </button>
          </div>
          <button className="btn btn-primary" type="submit">
            {eventForm.id ? "Mettre à jour" : "Créer l’événement"}
          </button>
          {message ? <p className="error-text">{message}</p> : null}
        </form>
      </Panel>

      <Panel title="Mes événements" subtitle="Vue de gestion, édition, annulation et désactivation de tickets.">
        <div className="cards-grid compact">
          {visibleEvents.map((event) => (
            <article className="mini-card" key={event.id}>
              <div className="row between wrap">
                <span className="chip">{event.status}</span>
                <span className="chip">{event.totalTicketsAvailable || 0} places</span>
              </div>
              <h4>{event.title}</h4>
              <p>{event.organizer?.organizationName || "N/A"}</p>
              <div className="meta-grid single">
                <span>{formatDateTime(event.startDate)}</span>
                <span>{event.city || event.location}</span>
              </div>
              <div className="row wrap">
                <button className="btn btn-secondary inline" onClick={() => loadIntoForm(event)} type="button">Éditer</button>
                {hasRole("ROLE_ADMIN") ? (
                  <button className="btn btn-secondary inline" onClick={() => void removeEvent(event.id)} type="button">Annuler</button>
                ) : null}
              </div>
              <div className="ticket-mini-list">
                {(event.tickets || []).map((ticket) => (
                  <div className="ticket-mini-item" key={ticket.id}>
                    <span>{ticket.name}</span>
                    <span>{formatMoney(ticket.price)}</span>
                    <button className="btn-link" onClick={() => void deactivateTicket(ticket.id)} type="button">
                      Désactiver
                    </button>
                  </div>
                ))}
              </div>
            </article>
          ))}
        </div>
        {!visibleEvents.length ? <EmptyState title="Aucun événement exploitable" text="Publie ou charge des événements visibles pour utiliser cette zone." /> : null}
      </Panel>

      <Panel title="Operations" subtitle="Check-in QR et statistiques par événement.">
        <div className="tools-layout">
          <form className="quick-tool" onSubmit={submitCheckIn}>
            <label>QR code à scanner</label>
            <input value={checkInCode} onChange={(event) => setCheckInCode(event.target.value)} />
            <button className="btn btn-secondary" type="submit">Valider le check-in</button>
          </form>
          <form className="quick-tool" onSubmit={fetchStats}>
            <label>ID événement</label>
            <input value={selectedEventId} onChange={(event) => setSelectedEventId(event.target.value)} />
            <button className="btn btn-secondary" type="submit">Charger les stats</button>
          </form>
        </div>
        {stats ? (
          <div className="stats-band">
            <article className="stat-slab">
              <span>Réservations confirmées</span>
              <strong>{stats.totalConfirmedBookings || 0}</strong>
            </article>
            <article className="stat-slab">
              <span>Revenu</span>
              <strong>{formatMoney(stats.totalRevenue || 0)}</strong>
            </article>
          </div>
        ) : null}
        <div className="cards-grid compact">
          {eventBookings.map((booking) => (
            <article className="mini-card" key={booking.id}>
              <h4>{booking.bookingReference}</h4>
              <p>{booking.user?.firstName} {booking.user?.lastName}</p>
              <div className="meta-grid single">
                <span>{booking.ticket?.name}</span>
                <span>{formatMoney(booking.totalPrice)}</span>
                <span>{booking.status}</span>
              </div>
            </article>
          ))}
        </div>
      </Panel>

      {hasRole("ROLE_ADMIN") ? (
        <Panel title="Administration utilisateurs" subtitle="Vue admin connectée au endpoint /api/users.">
          <div className="cards-grid compact">
            {users.map((user) => (
              <article className="mini-card" key={user.id}>
                <h4>{user.firstName} {user.lastName}</h4>
                <p>{user.email}</p>
                <div className="chip-row">
                  {(user.roles || []).map((role) => (
                    <span className="chip" key={role}>{role.replace("ROLE_", "")}</span>
                  ))}
                </div>
              </article>
            ))}
          </div>
        </Panel>
      ) : null}
    </div>
  );
}
