import { useEffect, useMemo, useState } from "react";
import Panel from "../components/ui/Panel";
import EmptyState from "../components/ui/EmptyState";
import ConfirmModal from "../components/ui/ConfirmModal";
import { Tabs, Tab } from "../components/ui/Tabs";
import { api } from "../lib/client";
import { formatDateTime, formatMoney, normalizePage, toApiDateTime, toDateTimeLocalValue } from "../lib/format";
import { useAuth } from "../context/AuthContext";
import { Plus, Pencil, Trash2, Ticket, BarChart3, ScanLine, Users } from "lucide-react";

const emptyTicket = () => ({
  id: "",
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
  const [confirmModal, setConfirmModal] = useState(null);
  const [loading, setLoading] = useState(false);

  const visibleEvents = useMemo(() => {
    if (hasRole("ROLE_ADMIN")) return events;
    const organizerId = profile?.organizer?.id;
    return events.filter((event) => event.organizer?.id === organizerId);
  }, [events, hasRole, profile?.organizer?.id]);

  useEffect(() => {
    void bootstrap();
  }, []);

  async function bootstrap() {
    setLoading(true);
    try {
      const [eventsResponse, usersResponse] = await Promise.allSettled([
        hasRole("ROLE_ADMIN") ? api.events.list() : api.events.my(auth),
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
    } finally {
      setLoading(false);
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
        id: ticket.id || null,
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
        id: ticket.id || "",
        name: ticket.name || "",
        description: ticket.description || "",
        price: String(ticket.price || ""),
        quantityTotal: String(ticket.quantityTotal || ""),
        saleStartDate: toDateTimeLocalValue(ticket.saleStartDate),
        saleEndDate: toDateTimeLocalValue(ticket.saleEndDate)
      }))
    });
  }

  function askRemoveEvent(id) {
    setConfirmModal({
      title: "Annuler l’événement ?",
      message: "Cette action est irréversible. Les réservations existantes ne seront pas supprimées, mais l’événement sera marqué comme annulé.",
      onConfirm: async () => {
        setConfirmModal(null);
        try {
          await api.events.remove(id, auth);
          await bootstrap();
          setMessage("Événement annulé.");
        } catch (error) {
          setMessage(error.message);
        }
      }
    });
  }

  function askDeactivateTicket(id) {
    setConfirmModal({
      title: "Désactiver ce ticket ?",
      message: "Le ticket ne sera plus disponible à la vente, mais les réservations existantes restent valides.",
      onConfirm: async () => {
        setConfirmModal(null);
        try {
          await api.tickets.deactivate(id, auth);
          await bootstrap();
          setMessage("Ticket désactivé.");
        } catch (error) {
          setMessage(error.message);
        }
      }
    });
  }

  async function fetchStats(event) {
    event.preventDefault();
    if (!selectedEventId) {
      setMessage("Sélectionne un événement.");
      return;
    }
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
      setCheckInCode("");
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
    <div className="studio-layout">
      {message ? (
        <div className="panel" style={{ padding: "0.9rem 1.2rem", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
          <span>{message}</span>
          <button className="btn btn-secondary inline" type="button" onClick={() => setMessage("")}>Fermer</button>
        </div>
      ) : null}

      <Tabs defaultIndex={0}>
        <Tab label={<><Plus size={15} /> Créer</>}>
          <Panel title="Nouvel événement" subtitle="Remplis le formulaire puis publie." actions={eventForm.id ? (
            <button className="btn btn-secondary inline" type="button" onClick={() => setEventForm(initialEventForm())}>
              Nouveau
            </button>
          ) : null}>
            <form className="stack-form" onSubmit={submitEvent}>
              <div className="input-grid">
                <div>
                  <label className="field-label">Titre</label>
                  <input placeholder="Titre de l’événement" value={eventForm.title} onChange={(e) => setEventForm((c) => ({ ...c, title: e.target.value }))} required />
                </div>
                <div>
                  <label className="field-label">Catégorie</label>
                  <input placeholder="Musique, Sport, Conférence…" value={eventForm.category} onChange={(e) => setEventForm((c) => ({ ...c, category: e.target.value }))} />
                </div>
              </div>
              <div>
                <label className="field-label">Description</label>
                <textarea placeholder="Décris l’expérience…" rows={4} value={eventForm.description} onChange={(e) => setEventForm((c) => ({ ...c, description: e.target.value }))} />
              </div>
              <div className="input-grid">
                <div>
                  <label className="field-label">Lieu</label>
                  <input placeholder="Lieu" value={eventForm.location} onChange={(e) => setEventForm((c) => ({ ...c, location: e.target.value }))} />
                </div>
                <div>
                  <label className="field-label">Ville</label>
                  <input placeholder="Ville" value={eventForm.city} onChange={(e) => setEventForm((c) => ({ ...c, city: e.target.value }))} />
                </div>
              </div>
              <div className="input-grid">
                <div>
                  <label className="field-label">Début</label>
                  <input type="datetime-local" value={eventForm.startDate} onChange={(e) => setEventForm((c) => ({ ...c, startDate: e.target.value }))} required />
                </div>
                <div>
                  <label className="field-label">Fin</label>
                  <input type="datetime-local" value={eventForm.endDate} onChange={(e) => setEventForm((c) => ({ ...c, endDate: e.target.value }))} />
                </div>
              </div>
              <div className="input-grid">
                <div>
                  <label className="field-label">Adresse</label>
                  <input placeholder="Adresse" value={eventForm.address} onChange={(e) => setEventForm((c) => ({ ...c, address: e.target.value }))} />
                </div>
                <div>
                  <label className="field-label">Image URL</label>
                  <input placeholder="https://…" value={eventForm.imageUrl} onChange={(e) => setEventForm((c) => ({ ...c, imageUrl: e.target.value }))} />
                </div>
              </div>
              <div className="input-grid">
                <div>
                  <label className="field-label">Capacité max</label>
                  <input type="number" min={1} placeholder="Capacité max" value={eventForm.maxCapacity} onChange={(e) => setEventForm((c) => ({ ...c, maxCapacity: e.target.value }))} />
                </div>
                <label className="toggle-row" style={{ alignSelf: "end", marginBottom: "0.4rem" }}>
                  <span>Événement public</span>
                  <input type="checkbox" checked={eventForm.isPublic} onChange={(e) => setEventForm((c) => ({ ...c, isPublic: e.target.checked }))} />
                </label>
              </div>

              <div className="ticket-stack">
                <label className="field-label">Tickets</label>
                {eventForm.tickets.map((ticket, index) => (
                  <div className="ticket-editor" key={`${ticket.name}-${index}`}>
                    <div className="row between">
                      <strong>Ticket {index + 1}</strong>
                      {eventForm.tickets.length > 1 ? (
                        <button className="btn btn-link" type="button" onClick={() => setEventForm((c) => ({ ...c, tickets: c.tickets.filter((_, i) => i !== index) }))}>
                          Retirer
                        </button>
                      ) : null}
                    </div>
                    <div className="input-grid">
                      <input placeholder="Nom ticket" value={ticket.name} onChange={(e) => updateTicket(index, "name", e.target.value)} required />
                      <input placeholder="Prix" type="number" step="0.01" value={ticket.price} onChange={(e) => updateTicket(index, "price", e.target.value)} required />
                    </div>
                    <textarea placeholder="Description ticket" value={ticket.description} onChange={(e) => updateTicket(index, "description", e.target.value)} />
                    <div className="input-grid">
                      <input placeholder="Quantité" type="number" min={1} value={ticket.quantityTotal} onChange={(e) => updateTicket(index, "quantityTotal", e.target.value)} required />
                      <div />
                    </div>
                    <div className="input-grid">
                      <input type="datetime-local" placeholder="Début vente" value={ticket.saleStartDate} onChange={(e) => updateTicket(index, "saleStartDate", e.target.value)} />
                      <input type="datetime-local" placeholder="Fin vente" value={ticket.saleEndDate} onChange={(e) => updateTicket(index, "saleEndDate", e.target.value)} />
                    </div>
                  </div>
                ))}
                <button className="btn btn-secondary inline icon-btn" type="button" onClick={() => setEventForm((c) => ({ ...c, tickets: [...c.tickets, emptyTicket()] }))}>
                  <Plus size={16} /> Ajouter un ticket
                </button>
              </div>

              <button className="btn btn-primary" type="submit">
                {eventForm.id ? "Mettre à jour" : "Créer l’événement"}
              </button>
            </form>
          </Panel>
        </Tab>

        <Tab label={<><Users size={15} /> Mes événements</>}>
          <Panel title="Mes événements" subtitle="Gère, édite et annule tes événements.">
            {loading ? <p>Chargement…</p> : (
              <>
                <div className="cards-grid compact">
                  {visibleEvents.map((event) => (
                    <article className="mini-card" key={event.id}>
                      <div className="row between wrap">
                        <span className={`chip ${toneClass(event.status)}`}>{event.status}</span>
                        <span className="chip">{event.totalTicketsAvailable || 0} places</span>
                      </div>
                      <h4>{event.title}</h4>
                      <p>{event.organizer?.organizationName || "N/A"}</p>
                      <div className="meta-grid single">
                        <span>{formatDateTime(event.startDate)}</span>
                        <span>{event.city || event.location}</span>
                      </div>
                      <div className="row wrap">
                        <button className="btn btn-secondary inline icon-btn" type="button" onClick={() => loadIntoForm(event)}>
                          <Pencil size={14} /> Éditer
                        </button>
                        <button className="btn btn-danger inline icon-btn" type="button" onClick={() => askRemoveEvent(event.id)}>
                          <Trash2 size={14} /> Annuler
                        </button>
                      </div>
                      <div className="ticket-mini-list">
                        {(event.tickets || []).map((ticket) => (
                          <div className="ticket-mini-item" key={ticket.id}>
                            <span>{ticket.name}</span>
                            <span>{formatMoney(ticket.price)}</span>
                            <button className="btn-link" type="button" onClick={() => askDeactivateTicket(ticket.id)}>
                              Désactiver
                            </button>
                          </div>
                        ))}
                      </div>
                    </article>
                  ))}
                </div>
                {!visibleEvents.length ? <EmptyState title="Aucun événement" text="Crée ton premier événement dans l’onglet Créer." /> : null}
              </>
            )}
          </Panel>
        </Tab>

        <Tab label={<><BarChart3 size={15} /> Stats & Check-in</>}>
          <div className="page-grid">
            <Panel title="Check-in QR" subtitle="Scanne ou saisis un QR code pour valider l’entrée.">
              <form className="quick-tool" onSubmit={submitCheckIn}>
                <label>QR code</label>
                <div className="input-grid" style={{ gridTemplateColumns: "1fr auto", gap: "0.6rem" }}>
                  <input value={checkInCode} placeholder="QR-XXXX-XXXX" onChange={(e) => setCheckInCode(e.target.value)} />
                  <button className="btn btn-primary" type="submit">
                    <ScanLine size={16} /> Valider
                  </button>
                </div>
              </form>
            </Panel>

            <Panel title="Statistiques par événement" subtitle="Choisir un événement pour voir les réservations et revenus.">
              <form className="quick-tool" onSubmit={fetchStats}>
                <label>ID événement</label>
                <div className="input-grid" style={{ gridTemplateColumns: "1fr auto", gap: "0.6rem" }}>
                  <input value={selectedEventId} placeholder="123" onChange={(e) => setSelectedEventId(e.target.value)} />
                  <button className="btn btn-primary" type="submit">
                    <BarChart3 size={16} /> Charger
                  </button>
                </div>
              </form>

              {stats ? (
                <div className="stats-band" style={{ marginTop: "1rem" }}>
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

              <div className="cards-grid compact" style={{ marginTop: "1rem" }}>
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
              {!eventBookings.length && stats ? <EmptyState title="Aucune réservation" text="Pas encore de réservation pour cet événement." /> : null}
            </Panel>
          </div>
        </Tab>
      </Tabs>

      {hasRole("ROLE_ADMIN") ? (
        <Panel title="Administration utilisateurs" subtitle="Gestion des comptes utilisateurs.">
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
          {!users.length ? <EmptyState title="Aucun utilisateur" text="La liste est vide." /> : null}
        </Panel>
      ) : null}

      <ConfirmModal
        open={!!confirmModal}
        title={confirmModal?.title}
        message={confirmModal?.message}
        danger
        onConfirm={confirmModal?.onConfirm}
        onCancel={() => setConfirmModal(null)}
      />
    </div>
  );
}

function toneClass(status) {
  if (status === "PUBLISHED") return "chip-success";
  if (status === "CANCELLED") return "chip-danger";
  return "chip-warm";
}
