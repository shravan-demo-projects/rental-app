// src/components/ProductFilter.tsx
import React, { useState } from "react";
import { X } from "lucide-react"; // npm install lucide-react for icons

interface ProductFilterProps {
  categories: string[];
  selectedCategory: string;
  maxPrice: number;
  onCategoryChange: (category: string) => void;
  onPriceChange: (price: number) => void;
}

const ProductFilter: React.FC<ProductFilterProps> = ({
  categories,
  selectedCategory,
  maxPrice,
  onCategoryChange,
  onPriceChange,
}) => {
  const [isMobileOpen, setIsMobileOpen] = useState(false);

  const handleApply = () => {
    setIsMobileOpen(false);
  };

  const FilterContent = () => (
    <div className="space-y-6 p-5">
      <div>
        <h3 className="text-xl font-semibold text-gray-800 mb-3 border-b pb-2">Category</h3>
        <ul className="space-y-3">
          {categories.map((cat) => (
            <li key={cat}>
              <label className="flex items-center cursor-pointer text-gray-700">
                <input
                  type="radio"
                  name="category"
                  value={cat}
                  checked={selectedCategory === cat}
                  onChange={(e) => onCategoryChange(e.target.value)}
                  className="form-radio h-4 w-4 text-teal-600 mr-3"
                />
                <span className="text-sm">{cat}</span>
              </label>
            </li>
          ))}
        </ul>
      </div>

      <div>
        <h3 className="text-xl font-semibold text-gray-800 mb-3 border-b pb-2">Max Price</h3>
        <div className="flex flex-col space-y-2">
          <input
            type="range"
            min={0}
            max={100}
            step={5}
            value={maxPrice}
            onChange={(e) => onPriceChange(Number(e.target.value))}
            className="w-full accent-chair-primary"
          />
          <div className="text-sm text-gray-600 text-right">
            Up to <span className="font-medium text-gray-800">${maxPrice}</span>
          </div>
        </div>
      </div>
    </div>
  );

  return (
    <>
      {/* Desktop Filter Sidebar */}
      <aside className="hidden md:block w-64 bg-white border border-gray-200 rounded-lg shadow-md sticky top-24 self-start">
        {FilterContent()}
      </aside>

      {/* Mobile Filter Button */}
      <div className="block md:hidden px-4 py-2">
        <button
          onClick={() => setIsMobileOpen(true)}
          className="w-20 border border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white font-semibold py-2 px-4 rounded-lg"
        >
          Filter
        </button>
      </div>

      {/* Mobile Drawer/Modal */}
      {isMobileOpen && (
        <div className="fixed inset-0 bg-black bg-opacity-50 z-50 flex justify-start">
          <div className="bg-white w-3/4 h-full shadow-lg relative p-4">
            <button
              onClick={() => setIsMobileOpen(false)}
              className="absolute top-4 right-4 text-gray-600 hover:text-red-500"
            >
              <X size={24} />
            </button>

            <h2 className="text-lg font-bold mb-4">Filter Products</h2>
            {FilterContent()}
            <button
              onClick={handleApply}
              className="mt-6 w-full bg-chair-primary text-white py-2 rounded-lg font-semibold"
            >
              Apply Filters
            </button>
          </div>
        </div>
      )}
    </>
  );
};

export default ProductFilter;
