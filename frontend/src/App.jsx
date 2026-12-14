import { motion, useReducedMotion } from "motion/react"
import {
  ArrowRight,
  CalendarDays,
  Compass,
  GripVertical,
  MapPin,
  Plane,
  Sparkles,
  Wallet,
} from "lucide-react"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Marquee } from "@/components/ui/marquee"
import { NumberTicker } from "@/components/ui/number-ticker"
import { TextGenerateEffect } from "@/components/ui/text-generate-effect"
import SpotlightCard from "@/components/SpotlightCard"
import BudgetChart from "@/demo/BudgetChart"
import ItinerarySortable from "@/demo/ItinerarySortable"
import TripMap from "@/demo/TripMap"

const DESTINATIONS = [
  "Hà Nội",
  "Đà Nẵng",
  "Hội An",
  "Đà Lạt",
  "Phú Quốc",
  "Sa Pa",
  "Ninh Bình",
  "Huế",
]

const LIBRARY_CARDS = [
  {
    icon: Sparkles,
    title: "Magic UI + Aceternity UI",
    body: "Text hiện dần (Aceternity), dải chữ chạy ngang và số đếm (Magic UI). Cài bằng registry shadcn, cần Motion.",
  },
  {
    icon: Compass,
    title: "React Bits",
    body: "Thẻ SpotlightCard phát sáng theo con trỏ. Component copy vào mã nguồn, dự án tự sở hữu.",
  },
  {
    icon: Wallet,
    title: "Recharts",
    body: "Biểu đồ ngân sách tách rõ số ước tính của AI và số thực tế người dùng nhập.",
  },
]

function Reveal({ children, delay = 0 }) {
  const reduceMotion = useReducedMotion()

  if (reduceMotion) return children

  return (
    <motion.div
      initial={{ opacity: 0, y: 16 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.2 }}
      transition={{ duration: 0.4, delay, ease: "easeOut" }}
    >
      {children}
    </motion.div>
  )
}

export default function App() {
  return (
    <div className="min-h-screen bg-background text-foreground">
      <a
        href="#demo"
        className="sr-only focus:not-sr-only focus:absolute focus:top-3 focus:left-3 focus:rounded-lg focus:bg-primary focus:px-4 focus:py-2 focus:text-primary-foreground"
      >
        Bỏ qua phần đầu trang
      </a>

      <header className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-6 py-6">
        <span className="flex items-center gap-2 font-heading text-lg font-semibold">
          <Plane aria-hidden="true" className="size-5 text-accent" />
          AI Travel Planner
        </span>
        <Badge variant="secondary">Trang demo UI</Badge>
      </header>

      <main id="demo" className="mx-auto flex max-w-5xl flex-col gap-16 px-6 pb-24">
        <section className="flex flex-col gap-6">
          <Reveal>
            <p className="text-sm font-medium tracking-wide text-muted-foreground uppercase">
              Design system · SRS mục 18
            </p>
            <h1 className="mt-2 font-heading text-4xl leading-tight font-semibold md:text-5xl">
              Lịch trình du lịch do AI đề xuất,
              <br />
              <span className="text-accent">bạn là người quyết định</span>
            </h1>
          </Reveal>

          <Reveal delay={0.1}>
            <div className="max-w-2xl text-muted-foreground">
              <TextGenerateEffect
                words="Trang này ghép các thư viện UI đã cài để kiểm tra token màu, chuyển động, biểu đồ, kéo thả và bản đồ trên cùng một màn hình."
              />
            </div>
          </Reveal>

          <Reveal delay={0.15}>
            <div className="flex flex-wrap items-center gap-3">
              <Button>
                Tạo chuyến đi
                <ArrowRight aria-hidden="true" />
              </Button>
              <Button variant="outline">Xem lịch trình mẫu</Button>
              <Button variant="ghost" disabled>
                Đang xử lý…
              </Button>
            </div>
          </Reveal>

          <Reveal delay={0.2}>
            <dl className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              {[
                { label: "Điểm đến gợi ý", value: 24, suffix: "" },
                { label: "Hoạt động đã xếp", value: 12, suffix: "" },
                { label: "Ngân sách còn lại", value: 3, suffix: " triệu" },
              ].map((stat) => (
                <div key={stat.label} className="rounded-xl border border-border bg-card p-4">
                  <dt className="text-xs text-muted-foreground">{stat.label}</dt>
                  <dd className="mt-1 font-heading text-2xl font-semibold">
                    <NumberTicker value={stat.value} />
                    {stat.suffix}
                  </dd>
                </div>
              ))}
            </dl>
          </Reveal>
        </section>

        <section aria-labelledby="marquee-title" className="flex flex-col gap-3">
          <h2 id="marquee-title" className="font-heading text-xl font-semibold">
            Điểm đến phổ biến
          </h2>
          <div className="rounded-xl border border-border bg-secondary/40 py-2 [--duration:28s] [--gap:1rem]">
            <Marquee pauseOnHover>
              {DESTINATIONS.map((name) => (
                <span
                  key={name}
                  className="flex items-center gap-2 rounded-full bg-card px-4 py-2 text-sm text-card-foreground"
                >
                  <MapPin aria-hidden="true" className="size-4 text-accent" />
                  {name}
                </span>
              ))}
            </Marquee>
          </div>
        </section>

        <section aria-labelledby="cards-title" className="flex flex-col gap-4">
          <h2 id="cards-title" className="font-heading text-xl font-semibold">
            Component demo
          </h2>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
            {LIBRARY_CARDS.map(({ icon: Icon, title, body }) => (
              <SpotlightCard
                key={title}
                theme="light"
                className="rounded-xl p-5"
                spotlightColor="rgba(233, 154, 98, 0.45)"
              >
                <Icon aria-hidden="true" className="size-5 text-primary" />
                <h3 className="mt-3 font-heading text-base font-semibold">{title}</h3>
                <p className="mt-2 text-sm text-muted-foreground">{body}</p>
              </SpotlightCard>
            ))}
          </div>
        </section>

        <section aria-labelledby="budget-title" className="flex flex-col gap-4">
          <h2 id="budget-title" className="font-heading text-xl font-semibold">
            Ngân sách theo ngày
          </h2>
          <Card>
            <CardHeader>
              <CardTitle>Chi phí dự kiến và thực tế</CardTitle>
              <CardDescription>
                Số của AI là ước tính, chưa xác minh. Số thực tế do người dùng nhập.
              </CardDescription>
            </CardHeader>
            <CardContent>
              <BudgetChart />
            </CardContent>
          </Card>
        </section>

        <section aria-labelledby="itinerary-title" className="flex flex-col gap-4">
          <h2 id="itinerary-title" className="font-heading text-xl font-semibold">
            Sắp xếp hoạt động
          </h2>
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <GripVertical aria-hidden="true" className="size-4 text-muted-foreground" />
                Ngày 1 · Hà Nội
              </CardTitle>
              <CardDescription>Kéo thả hoặc dùng nút mũi tên. Thứ tự mới chỉ đổi trên trang.</CardDescription>
            </CardHeader>
            <CardContent>
              <ItinerarySortable />
            </CardContent>
          </Card>
        </section>

        <section aria-labelledby="map-title" className="flex flex-col gap-4">
          <h2 id="map-title" className="font-heading text-xl font-semibold">
            Bản đồ hoạt động
          </h2>
          <Card>
            <CardContent className="pt-6">
              <TripMap />
            </CardContent>
          </Card>
        </section>

        <section aria-labelledby="form-title" className="flex flex-col gap-4">
          <h2 id="form-title" className="font-heading text-xl font-semibold">
            Form cơ bản
          </h2>
          <Card>
            <CardHeader>
              <CardTitle>Điểm đến</CardTitle>
              <CardDescription>Input có label, lỗi gắn với trường.</CardDescription>
            </CardHeader>
            <CardContent className="flex flex-col gap-4">
              <div className="flex flex-col gap-2">
                <label htmlFor="destination" className="text-sm font-medium">
                  Thành phố
                </label>
                <Input id="destination" placeholder="Ví dụ: Đà Nẵng" defaultValue="" />
                <p className="text-xs text-muted-foreground">
                  <CalendarDays aria-hidden="true" className="mr-1 inline size-3" />
                  Ngày đi dự kiến: 20/12/2026
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                <Badge>Ước tính</Badge>
                <Badge variant="secondary">Chưa xác minh</Badge>
                <Badge variant="outline">OPEN-007</Badge>
              </div>
            </CardContent>
          </Card>
        </section>
      </main>

      <footer className="border-t border-border px-6 py-8 text-center text-xs text-muted-foreground">
        Trang demo kỹ thuật, không phải màn hình nghiệp vụ. Dữ liệu là mẫu.
      </footer>
    </div>
  )
}
