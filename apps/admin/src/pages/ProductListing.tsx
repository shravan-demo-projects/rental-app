// src/pages/ProductListing.tsx
import React from "react";
import Header from "./Header";
import Footer from "./Footer";
import { Link } from "react-router-dom";

interface Product {
  id: number;
  name: string;
  description: string;
  pricePerDay: number;
  imageUrl: string;
}

const products: Product[] = [
  {
    id: 1,
    name: "Standard Wheelchair",
    description: "A reliable manual wheelchair suitable for everyday use.",
    pricePerDay: 15,
    imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1065280_left-1-768x768.jpg",
  },
  {
    id: 2,
    name: "Electric Wheelchair",
    description: "A comfortable electric wheelchair with rechargeable battery.",
    pricePerDay: 40,
    imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/03/Essential-knee-walkers-280x280-1-247x280.jpg",
  },
  {
    id: 3,
    name: "Folding Wheelchair",
    description: "A compact folding wheelchair for easy transport.",
    pricePerDay: 20,
    imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/picture-1-247x296.png",
  },
  {
    id: 4,
    name: "Heavy Duty Wheelchair",
    description: "Designed for bariatric patients requiring extra support.",
    pricePerDay: 50,
    imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/03/Essential-knee-walkers-280x280-1-247x280.jpg",
  },
  {
    id: 5,
    name: "Pediatric Wheelchair",
    description: "A wheelchair tailored for children with mobility needs.",
    pricePerDay: 25,
    imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1073638_left-1-247x296.jpg",
  },
  {
    id: 6,
    name: "Transport Chair",
    description: "A lightweight transport chair for short-distance use.",
    pricePerDay: 10,
    imageUrl: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1065270_right-1-247x296.jpg",
  },
];

const ProductListing = () => {
  return (
    <div className="flex flex-col min-h-screen mt-[80px] bg-gray-50 text-gray-900">
      <Header />
      <main className="flex-grow max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <h1 className="text-4xl font-bold text-center mb-8 text-teal-800">
          Wheelchair Rentals
        </h1>
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-8">
          {products.map(({ id, name, description, pricePerDay, imageUrl }) => (
            <div
              key={id}
              className="bg-white rounded-lg shadow-md overflow-hidden flex flex-col"
            >
              <img
                src={imageUrl}
                alt={name}
                className="h-full w-full object-cover"
              />
              <div className="p-4 flex flex-col flex-grow">
                <h2 className="text-xl font-semibold mb-2">{name}</h2>
                <p className="text-gray-700 flex-grow">{description}</p>
                <p className="mt-4 font-semibold text-teal-700">
                  ${pricePerDay} / day
                </p>
                <Link
                  to={`/products/${id}`}>
                    <button
                      className="mt-6 rounded-sm px-6 py-3 bg-chair-primary text-white hover:bg-chair-dark transition"
                    >
                      Details
                    </button>
                </Link>
              </div>
            </div>
          ))}
        </div>
      </main>
      <Footer />
    </div>
  );
};

export default ProductListing;
