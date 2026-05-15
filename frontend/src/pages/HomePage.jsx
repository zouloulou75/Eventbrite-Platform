import { startTransition, useEffect, useMemo, useState } from "react";
import Panel from "../components/ui/Panel";
import EmptyState from "../components/ui/EmptyState";
import EventCard from "../components/events/EventCard";
import { api } from "../lib/client";
import { booleanOrNull, emptyToNull, normalizePage, numberOrNull, toApiDateTime } from "../lib/format";

export default function HomePage() {
  const [events, setEvents] = useState([]);
  const [notice, setNotice] = useState("");
  const [filters, setFilters] = useState({
    keyword: "",
    category: "",
    city: "",
    status: "",
    isPublic: "",
    startDateFrom: "",
    startDateTo: "",
    minPrice: "",
    maxPrice: "",
    sortBy: "startDate"
  });

  useEffect(() => {
    void loadEvents();
  }, []);

  const stats = useMemo(() => {
    return {
      published: events.filter((event) => event.status === "PUBLISHED").length,
      upcoming: events.filter((event) => new Date(event.startDate) > new Date()).length,
      places: events.reduce((sum, event) => sum + Number(event.totalTicketsAvailable || 0), 0)
    };
  }, [events]);

  async function loadEvents(loader = api.events.list) {
    try {
      const response = await loader();
      const list = normalizePage(response);
      startTransition(() => setEvents(list));
      setNotice("");
    } catch (error) {
      setNotice(error.message);
    }
  }

  async function submitFilters(event) {
    event.preventDefault();

    await loadEvents(() =>
      api.events.filter({
        keyword: emptyToNull(filters.keyword),
        category: emptyToNull(filters.category),
        city: emptyToNull(filters.city),
        startDateFrom: toApiDateTime(filters.startDateFrom),
        startDateTo: toApiDateTime(filters.startDateTo),
        status: emptyToNull(filters.status),
        minPrice: numberOrNull(filters.minPrice),
        maxPrice: numberOrNull(filters.maxPrice),
        isPublic: booleanOrNull(filters.isPublic),
        sortBy: filters.sortBy,
        sortDirection: "ASC"
      })
    );
  }

  return (
    <div className="page-grid">
      <section className="hero-panel">
        <div>
          <span className="eyebrow">Public experience</span>
          <h3>Découverte, comparaison et réservation d’événements depuis une seule interface.</h3>
          <p>
            Parcours public complet avec recherche, prochaines dates, visibilité des tickets et passage direct vers l’achat.
          </p>
        </div>
        <div className="hero-stats">
          <article><strong>{stats.published}</strong><span>événements publiés</span></article>
          <article><strong>{stats.upcoming}</strong><span>dates à venir</span></article>
          <article><strong>{stats.places}</strong><span>places visibles</span></article>
        </div>
      </section>

      <Panel
        title="Catalogue"
        subtitle="Filtres métier connectés aux endpoints publics et aux pages d’événements."
        actions={(
          <>
            <button className="btn btn-secondary inline" type="button" onClick={() => void loadEvents()}>
              Tout afficher
            </button>
            <button className="btn btn-secondary inline" type="button" onClick={() => void loadEvents(api.events.upcoming)}>
              À venir
            </button>
          </>
        )}
      >
        <form className="filter-grid" onSubmit={submitFilters}>
          <input
            onChange={(event) => setFilters((current) => ({ ...current, keyword: event.target.value }))}
            placeholder="Mot-clé"
            value={filters.keyword}
          />
          <input
            onChange={(event) => setFilters((current) => ({ ...current, category: event.target.value }))}
            placeholder="Catégorie"
            value={filters.category}
          />
          <input
            onChange={(event) => setFilters((current) => ({ ...current, city: event.target.value }))}
            placeholder="Ville"
            value={filters.city}
          />
          <select value={filters.isPublic} onChange={(event) => setFilters((current) => ({ ...current, isPublic: event.target.value }))}>
            <option value="">Public / privé</option>
            <option value="true">Public</option>
            <option value="false">Privé</option>
          </select>
          <button className="btn btn-primary" type="submit">Appliquer</button>
        </form>
        {notice ? <p className="error-text">{notice}</p> : null}
        <div className="cards-grid">
          {events.map((event) => <EventCard event={event} key={event.id} />)}
        </div>
        {!events.length && !notice ? <EmptyState title="Aucun événement" text="Aucun événement ne correspond au filtre courant." /> : null}
      </Panel>
    </div>
  );
}
