import React, { useEffect, useMemo, useRef, useState } from 'react';
import L from 'leaflet';
import { BellRing, Crosshair, LocateFixed, Navigation, Radio } from 'lucide-react';
import { TraomAvatarBadge, TraomCard, TraomPrimaryButton, TraomTopBar } from '../components/TraomUI';
import { findDestinationMatch } from '../data/destinations';
import { useTraomStore } from '../store/useTraomStore';
import { formatRelativeTime } from '../utils/formatters';

export const LiveLocationScreen: React.FC<{
  tripId: string;
  onBack: () => void;
}> = ({ tripId, onBack }) => {
  const { state, publishLocation, requestMemberLocation, showToast } = useTraomStore();
  const trip = state.trips.find((t) => t.id === tripId);
  const mapElRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const layerRef = useRef<L.LayerGroup | null>(null);
  const [sharing, setSharing] = useState(false);

  const tripLocations = useMemo(
    () => state.locations.filter((l) => l.tripId === tripId),
    [state.locations, tripId],
  );

  const fallbackCenter = useMemo<[number, number]>(() => {
    if (tripLocations.length > 0) return [tripLocations[0].latitude, tripLocations[0].longitude];
    const match = findDestinationMatch(trip?.destination || 'Manali');
    return match ? [match.lat, match.lon] : [32.2432, 77.1892];
  }, [tripLocations, trip?.destination]);

  useEffect(() => {
    if (!mapElRef.current || mapRef.current) return;
    const map = L.map(mapElRef.current, {
      center: fallbackCenter,
      zoom: 13,
      zoomControl: true,
    });
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 18,
    }).addTo(map);
    layerRef.current = L.layerGroup().addTo(map);
    mapRef.current = map;
    return () => {
      map.remove();
      mapRef.current = null;
      layerRef.current = null;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!layerRef.current || !mapRef.current) return;
    const group = layerRef.current;
    group.clearLayers();

    tripLocations.forEach((loc) => {
      const isSelf = loc.uid === state.currentUserId;
      const initials = loc.displayName
        .split(' ')
        .map((p) => p[0])
        .join('')
        .slice(0, 2)
        .toUpperCase();

      if (loc.isSharing) {
        L.circle([loc.latitude, loc.longitude], {
          radius: Math.max(80, loc.accuracyMeters * 5),
          color: '#f2c14e',
          fillColor: '#f2c14e',
          fillOpacity: 0.14,
          weight: 1,
        }).addTo(group);
      }

      const icon = L.divIcon({
        className: 'traom-marker-icon',
        html: `
          <div style="position:relative;width:36px;height:36px;display:flex;align-items:center;justify-content:center;">
            ${loc.isSharing ? '<span class="traom-pulse-ring" style="position:absolute;inset:0;border-radius:9999px;border:2px solid #f2c14e;"></span>' : ''}
            <div style="position:relative;width:32px;height:32px;border-radius:9999px;background:${isSelf ? '#f2c14e' : '#1d1a12'};color:${isSelf ? '#0c0a06' : '#f2c14e'};border:2px solid #f2c14e;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:11px;box-shadow:0 4px 12px rgba(0,0,0,0.5);">
              ${initials}
            </div>
          </div>`,
        iconSize: [36, 36],
        iconAnchor: [18, 18],
      });

      L.marker([loc.latitude, loc.longitude], { icon })
        .bindPopup(
          `<div style="font-family:Inter,sans-serif;font-size:12px;">
            <strong>${loc.displayName}</strong><br/>
            ${loc.isSharing ? 'Live sharing' : 'Last known'} • ${formatRelativeTime(loc.updatedAt)}
          </div>`,
        )
        .addTo(group);
    });
  }, [tripLocations, state.currentUserId]);

  if (!trip) {
    return (
      <div className="p-6 text-center">
        <p className="text-sm text-[var(--text-secondary)]">Trip not found.</p>
        <TraomPrimaryButton onClick={onBack} className="mt-3">
          Back
        </TraomPrimaryButton>
      </div>
    );
  }

  const handleToggleShare = () => {
    if (sharing) {
      setSharing(false);
      const mine = tripLocations.find((l) => l.uid === state.currentUserId);
      publishLocation(
        trip.id,
        mine?.latitude || fallbackCenter[0],
        mine?.longitude || fallbackCenter[1],
        mine?.accuracyMeters || 15,
        false,
      );
      showToast('Stopped sharing live location');
      return;
    }

    setSharing(true);
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          publishLocation(trip.id, pos.coords.latitude, pos.coords.longitude, pos.coords.accuracy || 15, true);
          mapRef.current?.setView([pos.coords.latitude, pos.coords.longitude], 14);
          showToast('Live GPS location updated');
        },
        () => {
          const jitterLat = fallbackCenter[0] + (Math.random() - 0.5) * 0.008;
          const jitterLon = fallbackCenter[1] + (Math.random() - 0.5) * 0.008;
          publishLocation(trip.id, jitterLat, jitterLon, 18, true);
          mapRef.current?.setView([jitterLat, jitterLon], 14);
          showToast('Updated simulated pin near trip destination');
        },
        { timeout: 6000 },
      );
    } else {
      const jitterLat = fallbackCenter[0] + (Math.random() - 0.5) * 0.008;
      const jitterLon = fallbackCenter[1] + (Math.random() - 0.5) * 0.008;
      publishLocation(trip.id, jitterLat, jitterLon, 18, true);
      showToast('Updated simulated pin near trip destination');
    }
  };

  const centerOnCrew = () => {
    if (!mapRef.current || tripLocations.length === 0) return;
    const bounds = L.latLngBounds(tripLocations.map((l) => [l.latitude, l.longitude] as [number, number]));
    mapRef.current.fitBounds(bounds, { padding: [48, 48], maxZoom: 15 });
  };

  return (
    <div className="pb-16">
      <TraomTopBar
        title="Live Crew Map"
        subtitle={`${trip.name} • ${tripLocations.filter((l) => l.isSharing).length} live`}
        onBack={onBack}
        right={
          <button
            type="button"
            onClick={centerOnCrew}
            className="traom-icon-well flex h-9 w-9 items-center justify-center rounded-xl text-[var(--gold)]"
            aria-label="Center on crew"
          >
            <Crosshair className="h-4 w-4" />
          </button>
        }
      />

      <div className="mx-auto max-w-2xl space-y-4 px-4 pt-2">
        <div
          className={`traom-glass-gold traom-map-container overflow-hidden rounded-3xl ${
            state.isDark ? 'traom-map-dark' : ''
          }`}
        >
          <div ref={mapElRef} className="h-[360px] w-full bg-[var(--surface)]" />
        </div>

        <TraomCard className="flex flex-wrap items-center justify-between gap-3 p-4">
          <div className="flex items-center gap-2.5">
            <div className="traom-icon-well flex h-10 w-10 items-center justify-center rounded-xl text-[var(--gold)]">
              <Radio className={`h-5 w-5 ${sharing ? 'animate-pulse text-[var(--green-accent)]' : ''}`} />
            </div>
            <div>
              <p className="text-xs font-semibold text-[var(--text-primary)]">
                {sharing ? 'Sharing Your Live Pin' : 'Location Sharing Paused'}
              </p>
              <p className="text-[11px] text-[var(--text-secondary)]">
                Opt-in GPS with automatic fallback near {trip.destination}
              </p>
            </div>
          </div>
          <TraomPrimaryButton onClick={handleToggleShare} className="px-4 py-2 text-xs">
            <LocateFixed className="h-4 w-4" />
            {sharing ? 'Stop Sharing' : 'Share My Location'}
          </TraomPrimaryButton>
        </TraomCard>

        <TraomCard className="space-y-2.5 p-4">
          <h2 className="text-sm font-semibold text-[var(--text-primary)]">
            Crew Status ({trip.memberUids.length})
          </h2>
          {trip.memberUids.map((uid) => {
            const traveler = state.travelers.find((t) => t.uid === uid);
            const loc = tripLocations.find((l) => l.uid === uid);
            const isSelf = uid === state.currentUserId;
            return (
              <div
                key={uid}
                className="flex items-center justify-between gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-2.5"
              >
                <button
                  type="button"
                  onClick={() => {
                    if (loc && mapRef.current) {
                      mapRef.current.setView([loc.latitude, loc.longitude], 15);
                    }
                  }}
                  className="flex min-w-0 items-center gap-2.5 text-left"
                >
                  <TraomAvatarBadge
                    name={traveler?.name || loc?.displayName || 'Traveler'}
                    initials={traveler?.avatarInitials}
                    online={!!loc?.isSharing}
                    size="sm"
                  />
                  <div className="min-w-0">
                    <p className="truncate text-xs font-semibold text-[var(--text-primary)]">
                      {isSelf ? 'You' : traveler?.name || loc?.displayName || 'Member'}
                    </p>
                    <p className="truncate text-[10px] text-[var(--text-secondary)]">
                      {loc
                        ? `${loc.isSharing ? 'Live' : 'Last seen'} • ${formatRelativeTime(loc.updatedAt)} • ±${Math.round(loc.accuracyMeters)}m`
                        : 'No recent pin yet'}
                    </p>
                  </div>
                </button>
                <div className="flex shrink-0 items-center gap-1.5">
                  {loc && (
                    <button
                      type="button"
                      onClick={() => mapRef.current?.setView([loc.latitude, loc.longitude], 15)}
                      className="traom-icon-well flex h-8 w-8 items-center justify-center rounded-lg text-[var(--gold)]"
                      aria-label="Focus pin"
                    >
                      <Navigation className="h-3.5 w-3.5" />
                    </button>
                  )}
                  {!isSelf && (
                    <button
                      type="button"
                      onClick={() =>
                        requestMemberLocation(trip.id, uid, traveler?.name || loc?.displayName || 'Traveler')
                      }
                      className="traom-pill inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-[10px] font-semibold text-[var(--gold)]"
                    >
                      <BellRing className="h-3 w-3" />
                      Ping
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </TraomCard>
      </div>
    </div>
  );
};
