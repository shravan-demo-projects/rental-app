import React from "react";
import { ChevronDown } from "lucide-react";

interface SortDropdownProps {
  value: string;
  onChange: (value: string) => void;
}

const SortDropdown: React.FC<SortDropdownProps> = ({ value, onChange }) => {
  return (
    <div className="flex justify-end items-center lg:mb-6">
      <div className="relative w-auto max-w-md">
        <select
          value={value}
          onChange={(e) => onChange(e.target.value)}
          className="appearance-none w-auto bg-white border border-chair-primary text-chair-primary py-2 px-4 pr-10 rounded-md shadow-sm text-sm focus:outline-none focus:ring-2 focus:ring-chair-primary focus:border-chair-primary transition"
        >
          <option value="">Sort by</option>
          <option value="priceLowToHigh">Price: Low to High</option>
          <option value="priceHighToLow">Price: High to Low</option>
          <option value="nameAZ">Name: A to Z</option>
          <option value="nameZA">Name: Z to A</option>
        </select>
        <ChevronDown
          className="absolute top-1/2 right-3 transform -translate-y-1/2 pointer-events-none text-gray-500"
          size={20}
        />
      </div>
    </div>
  );
};

export default SortDropdown;
