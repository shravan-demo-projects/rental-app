// src/pages/ProductListing.tsx
import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import ProductFilter from "./ProductsFilter";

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

  return (
    <div className="flex flex-col min-h-screen bg-gray-50 text-gray-900">
      <main className="flex-grow max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <h1 className="text-2xl md:text-4xl font-bold text-start mb-10 text-chair-primary">
          Wheelchair Rentals
        </h1>

        <div className="flex flex-col md:flex-row gap-8">
          {/* Left: Filters */}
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

          {/* Right: Product Grid */}
          <section className="flex-grow min-h-[300px]">
            {filteredProducts.length > 0 ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                {filteredProducts.map(({ id, name, description, pricePerDay, imageUrl }) => (
                  <div key={id} className="bg-white rounded-lg shadow-md overflow-hidden flex flex-col">
                    <img src={imageUrl} alt={name} className="h-50 w-full object-cover" />
                    <div className="p-4 flex flex-col flex-grow">
                      <h2 className="text-xl font-semibold mb-2">{name}</h2>
                      <p className="text-gray-700 flex-grow">{description}</p>
                      <p className="mt-4 font-semibold text-teal-700">${pricePerDay} / day</p>
                      <Link to={`/products/${id}`}>
                        <button className="mt-6 rounded-sm px-6 py-3 bg-chair-primary text-white hover:bg-chair-dark transition">
                          Details
                        </button>
                      </Link>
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
