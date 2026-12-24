import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts"

const BUDGET_BY_DAY = [
  { day: "Ngày 1", estimated: 1200000, actual: 1350000 },
  { day: "Ngày 2", estimated: 1550000, actual: 1420000 },
  { day: "Ngày 3", estimated: 900000, actual: 980000 },
]

const VND = new Intl.NumberFormat("vi-VN", {
  style: "currency",
  currency: "VND",
  maximumFractionDigits: 0,
})

const formatAmount = (value: number | string | readonly (number | string)[] | undefined) => {
  const numeric = typeof value === "number" ? value : Number(value ?? 0)
  return Number.isFinite(numeric) ? VND.format(numeric) : String(value ?? "")
}

export default function BudgetChart() {
  return (
    <div className="h-72 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={BUDGET_BY_DAY} margin={{ top: 8, right: 8, left: 8, bottom: 0 }}>
          <CartesianGrid stroke="var(--color-border)" vertical={false} />
          <XAxis dataKey="day" stroke="var(--color-muted-foreground)" fontSize={12} tickLine={false} />
          <YAxis
            stroke="var(--color-muted-foreground)"
            fontSize={12}
            tickLine={false}
            axisLine={false}
            tickFormatter={(value: number) => `${value / 1000}k`}
          />
          <Tooltip
            contentStyle={{
              background: "var(--color-card)",
              border: "1px solid var(--color-border)",
              borderRadius: "0.75rem",
              color: "var(--color-card-foreground)",
            }}
            formatter={formatAmount}
          />
          <Legend wrapperStyle={{ fontSize: 12 }} />
          <Bar
            dataKey="estimated"
            name="Ước tính (AI)"
            fill="var(--color-secondary)"
            radius={[8, 8, 0, 0]}
          />
          <Bar dataKey="actual" name="Thực tế" fill="var(--color-accent)" radius={[8, 8, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
