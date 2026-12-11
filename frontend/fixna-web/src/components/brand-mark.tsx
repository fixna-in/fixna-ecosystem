import { BrandMark } from "@fixna/brand";

export function FixnaBrandMark({
  className,
  width = 42,
  height = 42,
}: {
  className?: string;
  width?: number;
  height?: number;
}) {
  return <BrandMark className={className} width={width} height={height} />;
}
