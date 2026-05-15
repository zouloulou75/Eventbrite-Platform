import { useEffect, useState } from "react";
import BookingCard from "../components/bookings/BookingCard";
import Panel from "../components/ui/Panel";
import EmptyState from "../components/ui/EmptyState";
import { api } from "../lib/client";
import { formatDateTime, formatMoney, normalizePage } from "../lib/format";
import { useAuth } from "../context/AuthContext";

export default function DashboardPage() {
  const { auth, profile } = useAuth();
  const [bookings, setBookings] = useState([]);
  const [lookup, setLookup] = useState({ reference: "", qrCode: "", paymentId: "", transactionId: "" });
  const [bookingResult, setBookingResult] = useState(null);
  const [paymentResult, setPaymentResult] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    void loadBookings();
  }, []);

  async function loadBookings() {
    try {
      const response = await api.bookings.my(0, 20, auth);
      setBookings(normalizePage(response));
    } catch (loadError) {
      setError(loadError.message);
    }
  }

  async function confirmPayment(id) {
    try {
      const response = await api.bookings.confirmPayment(id, auth);
      setBookingResult(response.data);
      await loadBookings();
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function cancelBooking(id) {
    try {
      const response = await api.bookings.cancel(id, "Annulation depuis le dashboard", auth);
      setBookingResult(response.data);
      await loadBookings();
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function submitReference(event) {
    event.preventDefault();
    try {
      const response = await api.bookings.byReference(lookup.reference, auth);
      setBookingResult(response.data);
      setPaymentResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function submitQr(event) {
    event.preventDefault();
    try {
      const response = await api.bookings.verifyQr(lookup.qrCode, auth);
      setBookingResult(response.data);
      setPaymentResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function submitPaymentId(event) {
    event.preventDefault();
    try {
      const response = await api.payments.byId(lookup.paymentId, auth);
      setPaymentResult(response.data);
      setBookingResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function submitTransaction(event) {
    event.preventDefault();
    try {
      const response = await api.payments.byTransaction(lookup.transactionId, auth);
      setPaymentResult(response.data);
      setBookingResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  return (
    <div className="page-grid dashboard-layout">
      <Panel title="Profil" subtitle="Vue synthétique du compte connecté et de son rôle sur la plateforme.">
        <div className="stats-band">
          <article className="stat-slab">
            <span>Utilisateur</span>
            <strong>{profile ? `${profile.firstName} ${profile.lastName}` : `${auth.firstName} ${auth.lastName}`}</strong>
          </article>
          <article className="stat-slab">
            <span>Email</span>
            <strong>{auth.email}</strong>
          </article>
          <article className="stat-slab">
            <span>Organisation</span>
            <strong>{profile?.organizer?.organizationName || "Aucune"}</strong>
          </article>
        </div>
      </Panel>

      <Panel title="Mes réservations" subtitle="Paiement, statut, QR code et annulation.">
        {error ? <p className="error-text">{error}</p> : null}
        <div className="cards-grid compact">
          {bookings.map((booking) => (
            <BookingCard
              booking={booking}
              key={booking.id}
              onCancel={() => void cancelBooking(booking.id)}
              onConfirm={() => void confirmPayment(booking.id)}
            />
          ))}
        </div>
        {!bookings.length ? <EmptyState title="Pas encore de réservation" text="Réserve un ticket depuis la page publique pour alimenter cet espace." /> : null}
      </Panel>

      <Panel title="Outils rapides" subtitle="Recherche par référence, QR ou paiement.">
        <div className="tools-layout">
          <form className="quick-tool" onSubmit={submitReference}>
            <label>Référence réservation</label>
            <input value={lookup.reference} onChange={(event) => setLookup((current) => ({ ...current, reference: event.target.value }))} />
            <button className="btn btn-secondary" type="submit">Ouvrir</button>
          </form>
          <form className="quick-tool" onSubmit={submitQr}>
            <label>QR code</label>
            <input value={lookup.qrCode} onChange={(event) => setLookup((current) => ({ ...current, qrCode: event.target.value }))} />
            <button className="btn btn-secondary" type="submit">Vérifier</button>
          </form>
          <form className="quick-tool" onSubmit={submitPaymentId}>
            <label>ID paiement</label>
            <input value={lookup.paymentId} onChange={(event) => setLookup((current) => ({ ...current, paymentId: event.target.value }))} />
            <button className="btn btn-secondary" type="submit">Charger</button>
          </form>
          <form className="quick-tool" onSubmit={submitTransaction}>
            <label>Transaction</label>
            <input value={lookup.transactionId} onChange={(event) => setLookup((current) => ({ ...current, transactionId: event.target.value }))} />
            <button className="btn btn-secondary" type="submit">Tracer</button>
          </form>
        </div>
      </Panel>

      {bookingResult ? (
        <Panel title="Réservation chargée" subtitle="Détail complet de la réservation recherchée.">
          <div className="detail-list">
            <div><span>Référence</span><strong>{bookingResult.bookingReference}</strong></div>
            <div><span>Événement</span><strong>{bookingResult.event?.title || "N/A"}</strong></div>
            <div><span>Montant</span><strong>{formatMoney(bookingResult.totalPrice)}</strong></div>
            <div><span>QR code</span><strong>{bookingResult.qrCode}</strong></div>
            <div><span>Check-in</span><strong>{bookingResult.isCheckedIn ? "Oui" : "Non"}</strong></div>
          </div>
        </Panel>
      ) : null}

      {paymentResult ? (
        <Panel title="Paiement chargé" subtitle="Lecture du flux de paiement lié à une réservation.">
          <div className="detail-list">
            <div><span>ID</span><strong>{paymentResult.id}</strong></div>
            <div><span>Montant</span><strong>{formatMoney(paymentResult.amount, paymentResult.currency)}</strong></div>
            <div><span>Méthode</span><strong>{paymentResult.paymentMethod}</strong></div>
            <div><span>Statut</span><strong>{paymentResult.status}</strong></div>
            <div><span>Transaction</span><strong>{paymentResult.transactionId || "En attente"}</strong></div>
            <div><span>Créé</span><strong>{formatDateTime(paymentResult.createdAt)}</strong></div>
          </div>
        </Panel>
      ) : null}
    </div>
  );
}
