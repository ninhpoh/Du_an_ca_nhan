import { useState } from "react"
import {
  DndContext,
  type DragEndEvent,
  KeyboardSensor,
  PointerSensor,
  closestCenter,
  useSensor,
  useSensors,
} from "@dnd-kit/core"
import {
  SortableContext,
  arrayMove,
  sortableKeyboardCoordinates,
  useSortable,
  verticalListSortingStrategy,
} from "@dnd-kit/sortable"
import { CSS } from "@dnd-kit/utilities"
import { GripVertical, MoveDown, MoveUp } from "lucide-react"

interface SortableActivity {
  id: string
  time: string
  title: string
}

const INITIAL_ACTIVITIES: SortableActivity[] = [
  { id: "act-1", time: "08:00", title: "Ăn sáng phở Hà Nội" },
  { id: "act-2", time: "10:00", title: "Tham quan Hồ Hoàn Kiếm" },
  { id: "act-3", time: "14:00", title: "Bảo tàng Dân tộc học" },
  { id: "act-4", time: "19:30", title: "Phố ẩm thực Tạ Hiện" },
]

interface SortableRowProps {
  item: SortableActivity
  index: number
  total: number
  onMove: (from: number, to: number) => void
}

function SortableRow({ item, index, total, onMove }: SortableRowProps) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: item.id,
  })

  const style = {
    transform: CSS.Transform.toString(transform),
    transition,
  }

  return (
    <li
      ref={setNodeRef}
      style={style}
      className={`flex items-center gap-3 rounded-xl border border-border bg-card px-3 py-2 ${
        isDragging ? "opacity-70 shadow-lg" : ""
      }`}
    >
      <button
        type="button"
        className="cursor-grab touch-none rounded-md p-1 text-muted-foreground hover:bg-secondary hover:text-secondary-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
        aria-label={`Kéo để đổi thứ tự: ${item.title}`}
        {...attributes}
        {...listeners}
      >
        <GripVertical aria-hidden="true" className="size-4" />
      </button>

      <span className="w-12 shrink-0 text-sm text-muted-foreground">{item.time}</span>
      <span className="flex-1 text-sm font-medium">{item.title}</span>

      <span className="flex gap-1">
        <button
          type="button"
          onClick={() => onMove(index, index - 1)}
          disabled={index === 0}
          className="rounded-md p-1 text-muted-foreground hover:bg-secondary focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none disabled:opacity-40"
          aria-label={`Đưa "${item.title}" lên`}
        >
          <MoveUp aria-hidden="true" className="size-4" />
        </button>
        <button
          type="button"
          onClick={() => onMove(index, index + 1)}
          disabled={index === total - 1}
          className="rounded-md p-1 text-muted-foreground hover:bg-secondary focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none disabled:opacity-40"
          aria-label={`Đưa "${item.title}" xuống`}
        >
          <MoveDown aria-hidden="true" className="size-4" />
        </button>
      </span>
    </li>
  )
}

export default function ItinerarySortable() {
  const [items, setItems] = useState<SortableActivity[]>(INITIAL_ACTIVITIES)

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 4 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates })
  )

  const move = (from: number, to: number) => {
    if (to < 0 || to >= items.length) return
    setItems((current) => arrayMove(current, from, to))
  }

  const handleDragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return
    const from = items.findIndex((item) => item.id === active.id)
    const to = items.findIndex((item) => item.id === over.id)
    move(from, to)
  }

  return (
    <div>
      <DndContext sensors={sensors} collisionDetection={closestCenter} onDragEnd={handleDragEnd}>
        <SortableContext items={items.map((item) => item.id)} strategy={verticalListSortingStrategy}>
          <ul className="flex flex-col gap-2">
            {items.map((item, index) => (
              <SortableRow
                key={item.id}
                item={item}
                index={index}
                total={items.length}
                onMove={move}
              />
            ))}
          </ul>
        </SortableContext>
      </DndContext>
      <p className="mt-3 text-xs text-muted-foreground">
        Kéo bằng chuột, hoặc dùng nút mũi tên / phím mũi tên khi nút kéo đang được chọn.
      </p>
    </div>
  )
}
