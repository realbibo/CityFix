import { AfterViewInit, Component, ElementRef, OnDestroy, effect, input, output, viewChild } from '@angular/core';
import * as L from 'leaflet';

export interface MapPoint { id?: string; lat: number; lng: number; label?: string; }

const TUNIS: L.LatLngTuple = [36.8065, 10.1815];

@Component({
  selector: 'app-map',
  standalone: true,
  template: '<div #box class="map" role="region" aria-label="Carte"></div>',
})
export class MapComponent implements AfterViewInit, OnDestroy {
  points = input<MapPoint[]>([]);
  picked = output<{ lat: number; lng: number }>();
  opened = output<string>();

  private readonly box = viewChild.required<ElementRef<HTMLDivElement>>('box');
  private readonly markers = L.layerGroup();
  private map?: L.Map;

  constructor() {
    effect(() => this.draw(this.points()));
  }

  ngAfterViewInit(): void {
    this.map = L.map(this.box().nativeElement).setView(TUNIS, 12);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19, attribution: '© OpenStreetMap',
    }).addTo(this.map);
    this.markers.addTo(this.map);
    this.map.on('click', e => this.picked.emit({ lat: e.latlng.lat, lng: e.latlng.lng }));
    this.draw(this.points());
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  private draw(points: MapPoint[]): void {
    if (!this.map) return;
    this.markers.clearLayers();
    for (const p of points) {
      const marker = L.circleMarker([p.lat, p.lng],
        { radius: 9, color: '#fff', weight: 2, fillColor: '#c2410c', fillOpacity: 1 });
      // textContent et non HTML : le titre est saisi par un citoyen
      if (p.label) marker.bindTooltip(Object.assign(document.createElement('span'), { textContent: p.label }));
      if (p.id) marker.on('click', () => this.opened.emit(p.id!));
      marker.addTo(this.markers);
    }
    if (points.length === 1) this.map.setView([points[0].lat, points[0].lng], Math.max(this.map.getZoom(), 14));
    if (points.length > 1) {
      this.map.fitBounds(L.latLngBounds(points.map(p => [p.lat, p.lng] as L.LatLngTuple)),
        { padding: [30, 30], maxZoom: 15 });
    }
  }
}
