import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import ProductFilter from "../ProductsFilter";
import SortDropdown from "@/components/SortDropdown";
import axios from "axios";

interface Product {
  productId: number;
  name: string;
  description: string;
  price: number;
  finalPrice: number; // Assuming this is the price after any discounts
  images: string;
  category: string;
}

const ProductListing = () => {
  const [products, setProducts] = useState<Product[]>([]);
  const [filteredProducts, setFilteredProducts] = useState<Product[]>([]);
  const [categories, setCategories] = useState<string[]>([]);
  const [sortOption, setSortOption] = useState<string>("");
  const [search, setSearch] = useState<string>("");

  const [filters, setFilters] = useState({
    selectedCategory: "All",
    maxPrice: 100,
  });

  useEffect(() => {
    axios
      .get("http://localhost:8080/products")
      .then((res) => {
        const data: Product[] = res.data.content || []; // Adjust according to your API response shape

        setProducts(data);

        // Extract unique categories and add "All" at start
        const uniqueCategories = Array.from(new Set(data.map((p) => p.category)));
        setCategories(["All", ...uniqueCategories]);

        // Optional: set maxPrice filter to highest price dynamically
        if (data.length > 0) {
          const maxPrice = Math.max(...data.map((p) => p.price));
          setFilters((prev) => ({ ...prev, maxPrice }));
        }
      })
      .catch((err) => {
        console.error("Failed to fetch products:", err);
        // Optionally, fallback to mock data or show error message
      });
  }, []);

  useEffect(() => {
    const result = products.filter((product) => {
      return (
        (filters.selectedCategory === "All" || product.category === filters.selectedCategory) &&
        product.price <= filters.maxPrice &&
        product.name.toLowerCase().includes(search.toLowerCase())
      );
    });
    setFilteredProducts(result);
  }, [filters, products, search]);

  const getSortedProducts = () => {
    const sorted = [...filteredProducts];
    switch (sortOption) {
      case "priceLowToHigh":
        return sorted.sort((a, b) => a.price - b.price);
      case "priceHighToLow":
        return sorted.sort((a, b) => b.price - a.price);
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
      <main className="flex-grow max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="flex flex-col md:flex-row justify-between items-start mb-8">
          <h1 className="text-2xl md:text-4xl font-bold text-start mb-8 text-chair-primary">
            Wheelchair Rentals
          </h1>

          <input
            type="text"
            placeholder="Search products..."
            className="border p-2 rounded w-full md:w-1/3"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>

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
                {getSortedProducts().map(({ productId, name, description, price, finalPrice, images, category }) => (
                  <div
                    key={productId}
                    className="bg-white border border-gray-200 rounded-2xl shadow-sm hover:shadow-xl transform hover:-translate-y-1 transition-all duration-300 overflow-hidden flex flex-col"
                  >
                    <div className="relative w-full min-h-56 overflow-hidden">
                      <img
                        src={images}
                        alt={name}
                        className=" object-cover object-center transition-transform duration-300 hover:scale-105"
                      />
                      <span className="absolute top-2 right-2 bg-chair-primary text-white text-xs font-medium px-3 py-1 rounded-full shadow space-x-1">
                        <span className="line-through opacity-70">${price}</span>
                        <span className="font-bold">${finalPrice}</span>
                      </span>
                    </div>

                    <div className="p-5 flex flex-col flex-grow">
                      <h2 className="text-lg font-semibold text-gray-800 mb-1">{name}</h2>
                      <p className="text-sm text-gray-600 flex-grow break-words line-clamp-2">{description}</p>
                      <div className="mt-4 flex items-center justify-between">
                        <span className="text-xs text-white bg-chair-primary px-2 py-1 rounded-full">
                          {category}
                        </span>
                        <Link to={`/products/${productId}`}>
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
