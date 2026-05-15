import { ButtonHTMLAttributes } from "react";
import { cn } from "../../lib/utils";

type Props = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: "primary" | "secondary" | "danger";
};

export function Button({ className, variant = "primary", ...props }: Props) {
  return (
    <button
      className={cn(
        "inline-flex items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold transition",
        variant === "primary" && "bg-ink text-white hover:bg-[#0d1a12]",
        variant === "secondary" && "bg-white/70 text-ink ring-1 ring-black/10 hover:bg-white",
        variant === "danger" && "bg-clay text-white hover:bg-[#8d3c33]",
        className
      )}
      {...props}
    />
  );
}

