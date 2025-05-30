import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import ProductFilter from "./ProductsFilter";
import SortDropdown from "@/components/SortDropdown";

interface Product {
  id: number;
  name: string;
  description: string;
  pricePerDay: number;
  imageUrl: string;
  category: string;
}

const ProductListing = () => {
  const [products, setProducts] = useState<Product[]>([]);
  const [filteredProducts, setFilteredProducts] = useState<Product[]>([]);
  const [categories, setCategories] = useState<string[]>([]);
  const [sortOption, setSortOption] = useState<string>("priceLowToHigh");

  const [filters, setFilters] = useState({
    selectedCategory: "All",
    maxPrice: 100,
  });

  useEffect(() => {
    const mockData: Product[] = [
      {
        id: 1,
        name: "Standard Wheelchair",
        description: "A reliable manual wheelchair suitable for everyday use.",
        pricePerDay: 15,
        imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1065280_left-1-768x768.jpg",
        category: "Manual",
      },
      {
        id: 2,
        name: "Electric Wheelchair",
        description: "A comfortable electric wheelchair with rechargeable battery.",
        pricePerDay: 40,
        imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/03/Essential-knee-walkers-280x280-1-247x280.jpg",
        category: "Electric",
      },
      {
        id: 3,
        name: "Folding Wheelchair",
        description: "A compact folding wheelchair for easy transport.",
        pricePerDay: 20,
        imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/picture-1-247x296.png",
        category: "Manual",
      },
      {
        id: 4,
        name: "Heavy Duty Wheelchair",
        description: "Designed for bariatric patients requiring extra support.",
        pricePerDay: 50,
        imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/03/Essential-knee-walkers-280x280-1-247x280.jpg",
        category: "Heavy Duty",
      },
      {
        id: 5,
        name: "Pediatric Wheelchair",
        description: "A wheelchair tailored for children with mobility needs.",
        pricePerDay: 25,
        imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1073638_left-1-247x296.jpg",
        category: "Pediatric",
      },
      {
        id: 6,
        name: "Transport Chair",
        description: "A lightweight transport chair for short-distance use.",
        pricePerDay: 10,
        imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1065270_right-1-247x296.jpg",
        category: "Transport",
      },
    ];

    setProducts(mockData);
    setCategories(["All", ...new Set(mockData.map((p) => p.category))]);
  }, []);

  useEffect(() => {
    const result = products.filter((product) => {
      return (
        (filters.selectedCategory === "All" || product.category === filters.selectedCategory) &&
        product.pricePerDay <= filters.maxPrice
      );
    });
    setFilteredProducts(result);
  }, [filters, products]);

  const getSortedProducts = () => {
    const sorted = [...filteredProducts];
    switch (sortOption) {
      case "priceLowToHigh":
        return sorted.sort((a, b) => a.pricePerDay - b.pricePerDay);
      case "priceHighToLow":
        return sorted.sort((a, b) => b.pricePerDay - a.pricePerDay);
      case "nameAZ":
        return sorted.sort((a, b) => a.name.localeCompare(b.name));
      case "nameZA":
        return sorted.sort((a, b) => b.name.localeCompare(a.name));
      default:
        return sorted;
    }
  };

  return (
    <div className="flex flex-col min-h-screen bg-gray-50 text-gray-900">
      <main className="flex-grow max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <h1 className="text-2xl md:text-4xl font-bold text-start mb-8 text-chair-primary">
          Wheelchair Rentals
        </h1>

        <div className="hidden lg:block">
          <SortDropdown value={sortOption} onChange={setSortOption} />
        </div>

        <div className="flex flex-col lg:flex-row gap-4 lg:gap-8">
          <div className="flex flex-row md:px-10 lg:px-0 justify-between items-center lg:flex-col items-center">
            <ProductFilter
              categories={categories}
              selectedCategory={filters.selectedCategory}
              maxPrice={filters.maxPrice}
              onCategoryChange={(category) =>
                setFilters((prev) => ({ ...prev, selectedCategory: category }))
              }
              onPriceChange={(price) =>
                setFilters((prev) => ({ ...prev, maxPrice: price }))
              }
            />

            <div className="lg:hidden flex justify-center">
              <SortDropdown value={sortOption} onChange={setSortOption} />
            </div>
          </div>

          <section className="flex-grow min-h-[300px]">
            {filteredProducts.length > 0 ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                {getSortedProducts().map(({ id, name, description, pricePerDay, imageUrl, category }) => (
                  <div
                    key={id}
                    className="bg-white border border-gray-200 rounded-2xl shadow-sm hover:shadow-xl transform hover:-translate-y-1 transition-all duration-300 overflow-hidden flex flex-col"
                  >
                    <div className="relative w-full h-56 overflow-hidden">
                      <img
                        src={imageUrl}
                        alt={name}
                        className=" object-cover object-center transition-transform duration-300 hover:scale-105"
                      />
                      <span className="absolute top-2 right-2 bg-teal-600 text-white text-xs font-medium px-3 py-1 rounded-full shadow">
                        ${pricePerDay}/day
                      </span>
                    </div>

                    <div className="p-5 flex flex-col flex-grow">
                      <h2 className="text-lg font-semibold text-gray-800 mb-1">{name}</h2>
                      <p className="text-sm text-gray-600 flex-grow">{description}</p>
                      <div className="mt-4 flex items-center justify-between">
                        <span className="text-xs text-white bg-chair-primary px-2 py-1 rounded-full">
                          {category}
                        </span>
                        <Link to={`/products/${id}`}>
                          <button className="text-sm font-medium px-4 py-2 rounded-md border border-chair-secondary bg-white text-chair-secondary hover:bg-chair-secondary hover:text-white transition">
                            View Details
                          </button>
                        </Link>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div className="flex items-center justify-center md:min-w-[900px] h-full text-center text-gray-600 text-lg py-20">
                <p>No products found. Try adjusting your filters.</p>
              </div>
            )}
          </section>
        </div>
      </main>
    </div>
  );
};

export default ProductListing;
