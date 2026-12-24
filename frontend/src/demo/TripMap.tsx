import { CircleMarker, MapContainer, Popup } from "react-leaflet"
import "leaflet/dist/leaflet.css"

interface DemoPoint {
  id: string
  name: string
  position: [number, number]
}

const POINTS: DemoPoint[] = [
  { id: "p1", name: "Hồ Hoàn Kiếm", position: [21.0285, 105.8542] },
  { id: "p2", name: "Bảo tàng Dân tộc học", position: [21.0405, 105.7986] },
  { id: "p3", name: "Phố Tạ Hiện", position: [21.0347, 105.8522] },
]

export default function TripMap() {
  return (
    <div>
      <div className="h-64 w-full overflow-hidden rounded-xl border border-border">
        <MapContainer
          center={[21.033, 105.835]}
          zoom={13}
          scrollWheelZoom={false}
          className="h-full w-full"
        >
          {POINTS.map((point) => (
            <CircleMarker
              key={point.id}
              center={point.position}
              radius={9}
              pathOptions={{
                color: "var(--color-primary)",
                fillColor: "var(--color-accent)",
                fillOpacity: 0.9,
                weight: 2,
              }}
            >
              <Popup>{point.name}</Popup>
            </CircleMarker>
          ))}
        </MapContainer>
      </div>
      <p className="mt-3 text-xs text-muted-foreground">
        Nền bản đồ để trống vì dự án chưa chọn nhà cung cấp tile (OPEN-007). Marker dùng toạ độ mẫu.
      </p>
    </div>
  )
}
